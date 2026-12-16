package com.memecommerce.order.app.burst.prepare;

import com.memecommerce.common.contract.retry.RetryDeferredException;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.inventory.port.export.service.InventoryOrderTxnOutboundPortV1;
import com.memecommerce.inventory.port.export.usecase.command.InventoryOrderTxnCommand;
import com.memecommerce.order.app.burst.prepare.snapshot.BurstOrderTargetSnapshot;
import com.memecommerce.order.app.burst.prepare.policy.BurstOrderQueueRetryPolicy;
import com.memecommerce.order.app.burst.prepare.policy.BurstPrepareProductOrderPolicy;
import com.memecommerce.order.contract.app.BurstPrepareProductOrderApplicationServiceV1;
import com.memecommerce.order.contract.queue.ProductOrderQueuePort;
import com.memecommerce.order.contract.queue.QueuedProductOrder;
import com.memecommerce.order.contract.queue.QueuedProductOrderStatus;
import com.memecommerce.order.contract.usecase.request.ConsumeProductOrderRequest;
import com.memecommerce.order.contract.usecase.request.PrepareOrderLineRequest;
import com.memecommerce.order.contract.usecase.response.PrepareOrderLineResponse;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.port.burst.prepare.BurstPrepareProductOrderServiceV1;
import com.memecommerce.order.port.burst.prepare.command.PrepareBurstProductOrderCommand;
import com.memecommerce.order.port.service.prepare.ProductOrderMessageServiceV1;
import com.memecommerce.product.port.export.service.ProductQueryOutboundPortV1;
import com.memecommerce.product.port.export.snapshot.BurstProductSalesSnapshot;
import com.memecommerce.product.port.export.snapshot.ProductSalesSnapshot;
import com.memecommerce.user.port.export.service.UserQueryOutboundPortV1;
import com.memecommerce.user.port.export.snapshot.UserSnapshot;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
@RequiredArgsConstructor
public final class BurstPrepareProductOrderApplicationServiceImplV1
    implements BurstPrepareProductOrderApplicationServiceV1 {
  private final ProductOrderQueuePort productOrderQueuePort;
  private final BurstPrepareProductOrderServiceV1 service;
  private final ProductQueryOutboundPortV1 productQueryOutboundPort;
  private final UserQueryOutboundPortV1 userQueryOutboundPort;
  private final BurstPrepareProductOrderPolicy policy;
  private final Clock clock;
  private final int maxQuantity;
  private final int maxOrdersPerBuyer;
  private final ProductOrderMessageServiceV1 messageService;
  private final InventoryOrderTxnOutboundPortV1 inventoryOrderTxnOutboundPort;
  private static final int MAX_RECEIVE_COUNT = 4;

  @Override public void recoverPendingPublishes() { productOrderQueuePort.recoverPendingPublishes(); }

  private void validate(PrepareOrderLineRequest request) {
    if (maxQuantity < 1 || maxOrdersPerBuyer < 1)
      throw OrderCustomException.operationFailed("주문 한도 설정이 올바르지 않습니다.");
    if (request.getItems().size() != 1 || !"PRODUCT".equals(request.getItems().get(0).getTargetType()))
      throw OrderCustomException.invalidArgument("타임세일은 상품 한 종류만 주문할 수 있습니다.");
    if (request.getItems().get(0).getQuantity() > maxQuantity)
      throw OrderCustomException.invalidArgument("타임세일 주문 수량 한도를 초과했습니다.");
  }

  public QueuedProductOrderStatus enqueue(PrepareOrderLineRequest request) {
    validate(request);
    // 1) 검증된 주문을 상품별 대기열에 접수한다.
    try {
      if (productOrderQueuePort.getStatus(request.getIdempotencyKey(), request.getOrderedSub()).isPresent()) {
        // 기간 종료 후의 재시도도 원래 접수에서 본문·소유권을 검증한다.
        return productOrderQueuePort.enqueue(QueuedProductOrder.of(request.getIdempotencyKey(),
            request.getOrderedSub(), request.getItems().get(0).getTargetId(), request.getRequestBody()));
      }
      var product = getPurchasableProduct(request.getItems().get(0).getTargetId());
      service.validateCampaign(product.campaignId());
      return productOrderQueuePort.enqueue(
          new QueuedProductOrder(
              request.getIdempotencyKey(), request.getOrderedSub(),
              request.getItems().get(0).getTargetId(), request.getRequestBody(), clock.millis(), product.campaignId()));
    } catch (RetryDeferredException deferred) {
      throw deferred;
    } catch (BusinessException exception) {
      throw OrderCustomException.from(exception);
    } catch (RuntimeException exception) {
      throw OrderCustomException.operationFailed("주문 대기열 접수에 실패했습니다.", exception);
    }
  }

  private PrepareOrderLineResponse prepareOrder(PrepareOrderLineRequest request) {
    return prepareOrder(request, clock.instant(), null);
  }

  private PrepareOrderLineResponse prepareOrder(PrepareOrderLineRequest request, Instant acceptedAt, String acceptedCampaign) {
    // 1) 요청과 사용자 주문 한도를 검증한다.
    validate(request);
    String id = policy.lineOrderId(request);
    var existing = service.get(id);

    // 2) 재시도는 수량 한도를 다시 차감하지 않는다.
    if (existing.isPresent()) {
      policy.validateLineRetry(request, request.getItems(), existing.get());
      return response(existing.get());
    }

    // 3) 상품 판매 상태와 기간을 확인한다.
    PrepareOrderLineRequest.Item item = request.getItems().get(0);
    BurstProductSalesSnapshot sale = getPurchasableProduct(item.getTargetId(), acceptedAt);
    ProductSalesSnapshot product = sale.product();
    Instant now = clock.instant();
    if (acceptedCampaign == null) service.validateCampaign(sale.campaignId());
    else if (!acceptedCampaign.equals(sale.campaignId()))
      throw OrderCustomException.invalidArgument("접수한 행사와 현재 행사 스냅샷이 다릅니다.");
    BurstOrderTargetSnapshot snapshot = BurstOrderTargetSnapshot.of(
        product.getId(), product.getPrice(), product.getStatus(),
        product.getName(), product.getDescription(), product.getOwnerSub());

    // 4) 배송지와 주문 계획을 생성한다.
    UserSnapshot profile = Boolean.TRUE.equals(request.getUseProfileShippingInfo())
        ? userQueryOutboundPort.getUserSnapshot(request.getOrderedSub()) : null;
    var command = policy.planLineCommand(request, id, request.getItems(), List.of(snapshot), profile);
    var writes = inventoryOrderTxnOutboundPort.plan(
        new InventoryOrderTxnCommand(
            item.getInventoryId(),
            item.getQuantity(),
            "RESERVE",
            "BURST",
            sale.campaignId(),
            now));

    var prepareOrder = service.prepare(
        new PrepareBurstProductOrderCommand(
            command,
            maxOrdersPerBuyer,
            sale.campaignId(),
            writes));

    return response(prepareOrder);
  }

  private BurstProductSalesSnapshot getPurchasableProduct(String id) {
    return getPurchasableProduct(id, clock.instant());
  }

  private BurstProductSalesSnapshot getPurchasableProduct(String id, Instant now) {
    var sale = productQueryOutboundPort.getBurstSalesSnapshot(id);
    var product = sale == null ? null : sale.product();
    if (now.isAfter(clock.instant())) throw OrderCustomException.invalidArgument("접수 시각이 올바르지 않습니다.");
    if (product == null || !id.equals(product.getId()) || !"ON_SALE".equals(product.getStatus())
        || product.getSaleStartAt() == null || product.getSaleEndAt() == null
        || now.isBefore(product.getSaleStartAt()) || !now.isBefore(product.getSaleEndAt())
        || sale.campaignId() == null || sale.campaignId().isBlank())
      throw OrderCustomException.invalidArgument("현재 구매할 수 없는 타임세일 상품입니다.");
    return sale;
  }

  public void consume(ConsumeProductOrderRequest request) {
    // 1) 메시지와 접수 상태를 확인한다.
    var order = messageService.readMessage(request.messageBody());
    var saved = getStatus(order.requestId(), order.orderedSub())
        .orElseThrow(() -> OrderCustomException.operationFailed("주문 접수 상태가 없습니다."));

    // 2) 완료된 메시지는 재전달되어도 주문을 다시 처리하지 않는다.
    if ("SUCCEEDED".equals(saved.status())) {
      productOrderQueuePort.confirmProcessingCompleted(order);
      return;
    }

    var retryTask = productOrderQueuePort.claimProcessing(order);
    if (retryTask != null && retryTask.getRetryState().isTerminal()) {
      if ("FAILED".equals(retryTask.getRetryState().getStatus())) {
        // 3) 마지막 저장 응답이 유실된 주문은 실제 커밋 여부를 확인한다.
        var input = messageService.toRequest(order);
        var existing = service.get(policy.lineOrderId(input));
        if (existing.isPresent()) {
          policy.validateLineRetry(input, input.getItems(), existing.get());
          productOrderQueuePort.succeeded(order.requestId(), order.orderedSub(), existing.get().getId());
          productOrderQueuePort.confirmProcessingCompleted(order);
        } else recordFailure(order, retryTask.getRetryState().getLastErrorCode());
      }
      return;
    }
    int attempts = retryTask == null ? request.receiveCount() : retryTask.getRetryState().getAttemptCount();
    PrepareOrderLineResponse result;
    try {
      // 4) 상품 주문과 재고 예약을 진행한다.
      result = order.acceptedAtEpochMillis() == null || order.campaignId() == null
          ? prepare(messageService.toRequest(order))
          : prepareOrder(messageService.toRequest(order), Instant.ofEpochMilli(order.acceptedAtEpochMillis()), order.campaignId());
    } catch (BusinessException exception) {
      // 5) 확정된 업무 실패는 기록하고 다음 주문을 진행한다.
      boolean retryable = BurstOrderQueueRetryPolicy.isRetryable(exception);
      if (!retryable || attempts >= MAX_RECEIVE_COUNT) recordFailure(order, exception.getErrorCode());
      productOrderQueuePort.retryProcessing(retryTask, exception.getErrorCode(), retryable);
      if (!retryable) return;
      throw OrderCustomException.from(exception);
    } catch (RuntimeException exception) {
      // 5) 처리 실패는 재시도하며 마지막 수신에서는 실패 상태를 남긴다.
      if (attempts >= MAX_RECEIVE_COUNT) recordFailure(order, "PROCESSING_FAILED");
      productOrderQueuePort.retryProcessing(retryTask, "PROCESSING_FAILED", true);
      throw OrderCustomException.operationFailed("주문 대기열 처리에 실패했습니다.", exception);
    }

    // 6) 주문 저장 후 접수 완료를 기록한다. 기록 실패는 메시지를 재전달한다.
    try {
      productOrderQueuePort.succeeded(order.requestId(), order.orderedSub(), result.getOrderId());
      productOrderQueuePort.completeProcessing(retryTask);
    } catch (RuntimeException exception) {
      throw OrderCustomException.operationFailed("주문 접수 완료 기록에 실패했습니다.", exception);
    }
  }

  public Optional<QueuedProductOrderStatus> getStatus(String requestId, String orderedSub) {
    try {
      return productOrderQueuePort.getStatus(requestId, orderedSub);
    } catch (OrderCustomException exception) {
      throw exception;
    } catch (RuntimeException exception) {
      throw OrderCustomException.operationFailed("주문 접수 상태를 조회할 수 없습니다.", exception);
    }
  }

  public PrepareOrderLineResponse prepare(PrepareOrderLineRequest request) {
    try {
      return prepareOrder(request);
    } catch (BusinessException exception) {
      throw OrderCustomException.from(exception);
    } catch (RuntimeException exception) {
      throw OrderCustomException.operationFailed("상품 주문 준비에 실패했습니다.", exception);
    }
  }

  private void recordFailure(QueuedProductOrder
      order, String errorCode) {
    try {
      productOrderQueuePort.failed(order.requestId(), order.orderedSub(), errorCode);
    } catch (RuntimeException exception) {
      throw OrderCustomException.operationFailed("주문 접수 실패 기록에 실패했습니다.", exception);
    }
  }

  private static PrepareOrderLineResponse response(Order order) {
    return PrepareOrderLineResponse.of(order.getId(), order.getIdempotencyKey(), order.getTotalPrice(),
        order.getStatus().getCode(), order.getLines().stream().map(line ->
          PrepareOrderLineResponse.Item.builder()
              .targetType(line.getTargetType().getCode())
              .targetId(line.getTargetId())
              .quantity(line.getQuantity())
              .unitPrice(line.getUnitPrice().toPlainString())
              .totalPrice(line.getTotalPrice().toPlainString())
              .targetItemColor(line.getTargetItemColor())
              .targetItemSize(line.getTargetItemSize())
              .build())
            .toList());
  }
}
