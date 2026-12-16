package com.memecommerce.order.app.burst.prepare;

import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.order.contract.app.GetEmojiItemOrderStatusUseCase;
import com.memecommerce.order.contract.queue.QueuedEmojiItemOrderStatus;
import com.memecommerce.order.domain.exception.OrderCustomException;
import java.util.Optional;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class GetEmojiItemOrderStatusService implements GetEmojiItemOrderStatusUseCase {
  private final GetEmojiItemOrderStatusUseCase query;

  @Override
  public Optional<QueuedEmojiItemOrderStatus> getStatus(String requestId, String orderedSub) {
    return getStatus(query, requestId, orderedSub);
  }

  static Optional<QueuedEmojiItemOrderStatus> getStatus(
      GetEmojiItemOrderStatusUseCase query, String requestId, String orderedSub) {
    try {
      return query.getStatus(requestId, orderedSub);
    } catch (BusinessException exception) {
      throw OrderCustomException.from(exception);
    } catch (RuntimeException exception) {
      throw OrderCustomException.operationFailed("주문 접수 상태를 조회할 수 없습니다.", exception);
    }
  }
}
