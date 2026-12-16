package com.memecommerce.order.contract.app;

import com.memecommerce.order.contract.queue.QueuedEmojiItemOrderStatus;
import com.memecommerce.order.contract.usecase.request.PrepareOrderLineRequest;

@FunctionalInterface
public interface EnqueueEmojiItemOrderUseCase {
  QueuedEmojiItemOrderStatus enqueue(PrepareOrderLineRequest request);
}
