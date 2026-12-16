package com.memecommerce.order.app.burst.prepare;

import com.memecommerce.commerce.catalog.port.export.service.CommerceCatalogQueryOutboundPortV1;
import com.memecommerce.commerce.catalog.port.export.usecase.query.GetCommerceCatalogQuery;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.order.app.burst.prepare.snapshot.BurstOrderTargetSnapshot;
import com.memecommerce.order.app.burst.prepare.policy.BurstOrderQueueRetryPolicy;
import com.memecommerce.order.app.burst.prepare.policy.BurstPrepareEmojiItemOrderPolicy;
import com.memecommerce.order.contract.app.CostOptimizedBurstEmojiItemOrderApplicationServiceV1;
import com.memecommerce.order.contract.queue.EmojiItemOrderQueuePort;
import com.memecommerce.order.contract.queue.QueuedEmojiItemOrder;
import com.memecommerce.order.contract.queue.QueuedEmojiItemOrderStatus;
import com.memecommerce.order.contract.usecase.request.ConsumeEmojiItemOrderRequest;
import com.memecommerce.order.contract.usecase.request.PrepareOrderLineRequest;
import com.memecommerce.order.contract.usecase.response.PrepareOrderLineResponse;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderType;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.port.burst.prepare.BurstPrepareEmojiItemOrderServiceV1;
import com.memecommerce.order.port.service.prepare.EmojiItemOrderMessageServiceV1;
import java.util.Optional;
import java.util.function.Supplier;
import java.util.logging.Logger;
import lombok.RequiredArgsConstructor;
@RequiredArgsConstructor
public final class CostOptimizedBurstPrepareEmojiItemOrderApplicationServiceImplV1
    implements CostOptimizedBurstEmojiItemOrderApplicationServiceV1 {
  private static final Logger LOG = Logger.getLogger(
      CostOptimizedBurstPrepareEmojiItemOrderApplicationServiceImplV1.class.getName());

  private final EmojiItemOrderQueuePort queue;
  private final BurstPrepareEmojiItemOrderServiceV1 service;
  private final CommerceCatalogQueryOutboundPortV1 catalog;
  private final EmojiItemOrderMessageServiceV1 messages;
  private final BurstPrepareEmojiItemOrderPolicy policy;
  private final int maxAttempts;

  @Override
  public QueuedEmojiItemOrderStatus enqueue(PrepareOrderLineRequest request) {
    return EnqueueEmojiItemOrderService.enqueue(queue, messages, request);
  }

  @Override
  public PrepareOrderLineResponse prepare(PrepareOrderLineRequest request) {
    try {
      EnqueueEmojiItemOrderService.validate(request);
      String orderId = policy.lineOrderId(request);
      var existing = service.get(orderId);
      if (existing.isPresent()) {
        policy.validateLineRetry(request, request.getItems(), existing.get());
        return response(existing.get());
      }
      return prepareNew(request);
    } catch (BusinessException exception) {
      throw OrderCustomException.from(exception);
    } catch (RuntimeException exception) {
      throw OrderCustomException.operationFailed("이모지 아이템 주문 준비에 실패했습니다.", exception);
    }
  }

  private PrepareOrderLineResponse prepareNew(PrepareOrderLineRequest request) {
    String orderId = policy.lineOrderId(request);
    var snapshots = request.getItems().stream().map(item -> {
      var snapshot = observe(request.getIdempotencyKey(), "catalog_lookup",
          () -> catalog.getSnapshotByTarget(GetCommerceCatalogQuery.of(item.getTargetId(), item.getTargetType())));
      return BurstOrderTargetSnapshot.builder().targetId(snapshot.getTargetId())
          .targetType(OrderType.findByCodeOrName(snapshot.getTargetType())
              .orElseThrow(() -> new OrderCustomException(OrderExceptionCode.NOT_FOUND)))
          .price(snapshot.getPrice()).status(snapshot.getStatus()).name(snapshot.getName())
          .description(snapshot.getDescription()).coverImageKey(snapshot.getThumbnailImageKey())
          .ownerSub(snapshot.getOwnerSub()).build();
    }).toList();
    var command = policy.planLineCommand(request, orderId, request.getItems(), snapshots, null);
    return response(observe(request.getIdempotencyKey(), "order_persist", () -> service.prepare(command)));
  }

  private static <T> T observe(String requestId, String stage, Supplier<T> operation) {
    long started = System.nanoTime();
    boolean success = false;
    try {
      T result = operation.get();
      success = true;
      return result;
    } finally {
      LOG.info("event=burst_order_stage requestId=" + requestId + " stage=" + stage
          + " success=" + success + " elapsedMs=" + (System.nanoTime() - started) / 1_000_000);
    }
  }

  private static PrepareOrderLineResponse response(Order order) {
    return PrepareOrderLineResponse.of(order.getId(), order.getIdempotencyKey(), order.getTotalPrice(),
        order.getStatus().getCode(), order.getLines().stream().map(line ->
            PrepareOrderLineResponse.Item.builder().targetType(line.getTargetType().getCode())
                .targetId(line.getTargetId()).quantity(line.getQuantity())
                .unitPrice(line.getUnitPrice().toPlainString()).totalPrice(line.getTotalPrice().toPlainString())
                .targetItemColor(line.getTargetItemColor()).targetItemSize(line.getTargetItemSize()).build()).toList());
  }

  @Override
  public Optional<QueuedEmojiItemOrderStatus> getStatus(String requestId, String orderedSub) {
    return GetEmojiItemOrderStatusService.getStatus(queue::getStatus, requestId, orderedSub);
  }

  @Override
  public void recoverPendingPublishes() { queue.recoverPendingPublishes(); }

  @Override
  public void consume(ConsumeEmojiItemOrderRequest request) {
    var order = messages.readMessage(request.messageBody());
    var input = messages.toRequest(order);
    EnqueueEmojiItemOrderService.validate(input);
    // 이미 커밋된 주문은 lease 만료를 기다리거나 상품 정책을 다시 적용하지 않고 보정한다.
    var existing = service.get(policy.lineOrderId(input));
    if (existing.isPresent()) {
      policy.validateLineRetry(input, input.getItems(), existing.get());
      queue.succeeded(order.requestId(), order.orderedSub(), existing.get().getId());
      queue.confirmProcessingCompleted(order);
      return;
    }
    var status = getStatus(order.requestId(), order.orderedSub())
        .orElseThrow(() -> OrderCustomException.operationFailed("주문 접수 상태가 없습니다."));
    if ("SUCCEEDED".equals(status.status())) {
      queue.confirmProcessingCompleted(order);
      return;
    }
    var task = queue.claimProcessing(order);
    if (task != null && task.getRetryState().isTerminal()) {
      if ("FAILED".equals(task.getRetryState().getStatus())) {
        // 커밋 응답이 유실된 경우 기존 주문을 확인하고 실패 결과를 보정한다.
        existing = service.get(policy.lineOrderId(input));
        if (existing.isPresent()) {
          policy.validateLineRetry(input, input.getItems(), existing.get());
          queue.succeeded(order.requestId(), order.orderedSub(), existing.get().getId());
          queue.confirmProcessingCompleted(order);
        } else {
          queue.failed(order.requestId(), order.orderedSub(), task.getRetryState().getLastErrorCode());
        }
      }
      return;
    }
    int attempts = task == null ? request.receiveCount() : task.getRetryState().getAttemptCount();
    PrepareOrderLineResponse result;
    try {
      result = prepareNew(input);
    } catch (BusinessException exception) {
      boolean retryable = BurstOrderQueueRetryPolicy.isRetryable(exception);
      boolean exhausted = !retryable || attempts >= maxAttempts;
      LOG.info("event=burst_order_retry_decision requestId=" + order.requestId()
          + " attempt=" + attempts + " retry=" + !exhausted + " code=" + exception.getErrorCode());
      queue.retryProcessing(task, exception.getErrorCode(), !exhausted);
      if (exhausted) {
        reconcile(order, input, exception.getErrorCode());
        return;
      }
      throw OrderCustomException.from(exception);
    } catch (RuntimeException exception) {
      boolean exhausted = attempts >= maxAttempts;
      LOG.info("event=burst_order_retry_decision requestId=" + order.requestId()
          + " attempt=" + attempts + " retry=" + !exhausted + " code=PROCESSING_FAILED");
      queue.retryProcessing(task, "PROCESSING_FAILED", !exhausted);
      if (exhausted) {
        reconcile(order, input, "PROCESSING_FAILED");
        return;
      }
      throw OrderCustomException.operationFailed("이모지 아이템 주문 처리에 실패했습니다.", exception);
    }
    // 결과 기록 실패는 재전달한다. 주문 자체는 일반 주문의 멱등 키로 보호된다.
    queue.succeeded(order.requestId(), order.orderedSub(), result.getOrderId());
    queue.completeProcessing(task);
  }

  @Override
  public void reconcileDeadLetter(ConsumeEmojiItemOrderRequest request) {
    var order = messages.readMessage(request.messageBody());
    var input = messages.toRequest(order);
    EnqueueEmojiItemOrderService.validate(input);
    reconcile(order, input, "DLQ_EXHAUSTED");
  }

  private void reconcile(QueuedEmojiItemOrder order, PrepareOrderLineRequest input, String code) {
    var existing = service.get(policy.lineOrderId(input));
    if (existing.isPresent()) {
      policy.validateLineRetry(input, input.getItems(), existing.get());
      queue.succeeded(order.requestId(), order.orderedSub(), existing.get().getId());
      queue.confirmProcessingCompleted(order);
    } else {
      var status = queue.getStatus(order.requestId(), order.orderedSub()).orElseThrow(
          () -> OrderCustomException.operationFailed("DLQ 주문 접수 내역이 없습니다."));
      // 성공 기록을 실패로 덮어쓰지 않는다. 조회 불일치는 운영자가 조사할 수 있게 남긴다.
      if ("SUCCEEDED".equals(status.status()))
        throw OrderCustomException.operationFailed("성공 상태와 실제 주문이 일치하지 않습니다.");
      queue.failed(order.requestId(), order.orderedSub(), code);
    }
    LOG.info("event=burst_order_reconciled requestId=" + order.requestId()
        + " orderPresent=" + existing.isPresent() + " trigger=" + code);
  }
}
