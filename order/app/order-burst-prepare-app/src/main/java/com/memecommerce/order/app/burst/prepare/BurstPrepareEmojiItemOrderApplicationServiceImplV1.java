package com.memecommerce.order.app.burst.prepare;

import com.memecommerce.commerce.catalog.port.export.service.CommerceCatalogQueryOutboundPortV1;
import com.memecommerce.commerce.catalog.port.export.usecase.query.GetCommerceCatalogQuery;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.order.app.burst.prepare.snapshot.BurstOrderTargetSnapshot;
import com.memecommerce.order.app.burst.prepare.policy.BurstOrderQueueRetryPolicy;
import com.memecommerce.order.app.burst.prepare.policy.BurstPrepareEmojiItemOrderPolicy;
import com.memecommerce.order.contract.app.BurstPrepareEmojiItemOrderApplicationServiceV1;
import com.memecommerce.order.contract.queue.EmojiItemOrderQueuePort;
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
import lombok.RequiredArgsConstructor;
@RequiredArgsConstructor
public final class BurstPrepareEmojiItemOrderApplicationServiceImplV1
    implements BurstPrepareEmojiItemOrderApplicationServiceV1 {
  private static final int MAX_RECEIVE_COUNT = 4;
  private final EmojiItemOrderQueuePort queue;
  private final BurstPrepareEmojiItemOrderServiceV1 service;
  private final CommerceCatalogQueryOutboundPortV1 catalog;
  private final EmojiItemOrderMessageServiceV1 messages;
  private final BurstPrepareEmojiItemOrderPolicy policy;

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
      var snapshots = request.getItems().stream().map(item -> {
        var snapshot = catalog.getSnapshotByTarget(GetCommerceCatalogQuery.of(item.getTargetId(), item.getTargetType()));
        return BurstOrderTargetSnapshot.builder().targetId(snapshot.getTargetId())
            .targetType(OrderType.findByCodeOrName(snapshot.getTargetType())
                .orElseThrow(() -> new OrderCustomException(OrderExceptionCode.NOT_FOUND)))
            .price(snapshot.getPrice()).status(snapshot.getStatus()).name(snapshot.getName())
            .description(snapshot.getDescription()).coverImageKey(snapshot.getThumbnailImageKey())
            .ownerSub(snapshot.getOwnerSub()).build();
      }).toList();
      return response(service.prepare(policy.planLineCommand(
          request, orderId, request.getItems(), snapshots, null)));
    } catch (BusinessException exception) {
      throw OrderCustomException.from(exception);
    } catch (RuntimeException exception) {
      throw OrderCustomException.operationFailed("이모지 아이템 주문 준비에 실패했습니다.", exception);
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
        var existing = service.get(policy.lineOrderId(input));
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
      result = prepare(input);
    } catch (BusinessException exception) {
      boolean retryable = BurstOrderQueueRetryPolicy.isRetryable(exception);
      if (!retryable || attempts >= MAX_RECEIVE_COUNT)
        queue.failed(order.requestId(), order.orderedSub(), exception.getErrorCode());
      queue.retryProcessing(task, exception.getErrorCode(), retryable);
      if (!retryable) return;
      throw OrderCustomException.from(exception);
    } catch (RuntimeException exception) {
      if (attempts >= MAX_RECEIVE_COUNT)
        queue.failed(order.requestId(), order.orderedSub(), "PROCESSING_FAILED");
      queue.retryProcessing(task, "PROCESSING_FAILED", true);
      throw OrderCustomException.operationFailed("이모지 아이템 주문 처리에 실패했습니다.", exception);
    }
    // 결과 기록 실패는 재전달한다. 주문 자체는 일반 주문의 멱등 키로 보호된다.
    queue.succeeded(order.requestId(), order.orderedSub(), result.getOrderId());
    queue.completeProcessing(task);
  }
}
