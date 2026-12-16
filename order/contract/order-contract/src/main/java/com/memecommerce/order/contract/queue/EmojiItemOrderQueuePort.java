package com.memecommerce.order.contract.queue;

import java.util.Optional;
import com.memecommerce.common.contract.retry.RetryTask;

public interface EmojiItemOrderQueuePort {
  QueuedEmojiItemOrderStatus enqueue(QueuedEmojiItemOrder order);
  Optional<QueuedEmojiItemOrderStatus> getStatus(String requestId, String orderedSub);
  void succeeded(String requestId, String orderedSub, String orderId);
  void failed(String requestId, String orderedSub, String errorCode);

  default RetryTask claimProcessing(QueuedEmojiItemOrder order) { return null; }
  default void retryProcessing(RetryTask task, String errorCode, boolean retryable) {}
  default void completeProcessing(RetryTask task) {}
  default void confirmProcessingCompleted(QueuedEmojiItemOrder order) {}
  default void recoverPendingPublishes() {}
}
