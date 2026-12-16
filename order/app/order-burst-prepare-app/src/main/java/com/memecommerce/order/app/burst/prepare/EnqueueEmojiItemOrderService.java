package com.memecommerce.order.app.burst.prepare;

import com.memecommerce.common.contract.retry.RetryDeferredException;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.order.contract.app.EnqueueEmojiItemOrderUseCase;
import com.memecommerce.order.contract.queue.EmojiItemOrderQueuePort;
import com.memecommerce.order.contract.queue.QueuedEmojiItemOrder;
import com.memecommerce.order.contract.queue.QueuedEmojiItemOrderStatus;
import com.memecommerce.order.contract.usecase.request.PrepareOrderLineRequest;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.port.service.prepare.EmojiItemOrderMessageServiceV1;
import java.util.Set;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class EnqueueEmojiItemOrderService implements EnqueueEmojiItemOrderUseCase {
  private final EmojiItemOrderQueuePort queue;
  private final EmojiItemOrderMessageServiceV1 messages;

  @Override
  public QueuedEmojiItemOrderStatus enqueue(PrepareOrderLineRequest request) {
    return enqueue(queue, messages, request);
  }

  static QueuedEmojiItemOrderStatus enqueue(
      EmojiItemOrderQueuePort queue, EmojiItemOrderMessageServiceV1 messages, PrepareOrderLineRequest request) {
    validate(request);
    if (request.getRequestBody() == null || request.getRequestBody().isBlank())
      throw OrderCustomException.invalidArgument("비동기 주문 요청 본문이 필요합니다.");
    var item = request.getItems().get(0);
    var order = QueuedEmojiItemOrder.of(request.getIdempotencyKey(), request.getOrderedSub(),
        item.getTargetId(), item.getTargetType(), request.getRequestBody());
    // 접수 데이터와 소비자가 읽을 본문이 같은 주문인지 발행 전에 확인한다.
    var decoded = messages.toRequest(order);
    if (!item.getTargetId().equals(decoded.getItems().get(0).getTargetId())
        || !item.getTargetType().equals(decoded.getItems().get(0).getTargetType())
        || item.getQuantity() != decoded.getItems().get(0).getQuantity()
        || item.getRequestedUnitPrice().compareTo(decoded.getItems().get(0).getRequestedUnitPrice()) != 0)
      throw OrderCustomException.invalidArgument("주문 요청 본문이 일치하지 않습니다.");
    try {
      return queue.enqueue(order);
    } catch (RetryDeferredException deferred) {
      throw deferred;
    } catch (BusinessException exception) {
      throw OrderCustomException.from(exception);
    } catch (RuntimeException exception) {
      throw OrderCustomException.operationFailed("이모지 아이템 주문 접수에 실패했습니다.", exception);
    }
  }

  static void validate(PrepareOrderLineRequest request) {
    if (request.getItems().size() != 1
        || !Set.of("EMOJI", "MEME_EMOJI").contains(request.getItems().get(0).getTargetType())
        || request.getItems().get(0).getQuantity() != 1L)
      throw OrderCustomException.invalidArgument("이모지 아이템 한 종류를 1개만 주문할 수 있습니다.");
  }
}
