package com.memecommerce.order.contract.app;

import com.memecommerce.order.contract.queue.QueuedEmojiItemOrderStatus;
import java.util.Optional;

@FunctionalInterface
public interface GetEmojiItemOrderStatusUseCase {
  Optional<QueuedEmojiItemOrderStatus> getStatus(String requestId, String orderedSub);
}
