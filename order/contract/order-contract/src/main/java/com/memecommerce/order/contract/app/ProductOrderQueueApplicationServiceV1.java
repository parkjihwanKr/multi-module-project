package com.memecommerce.order.contract.app;

import com.memecommerce.order.contract.queue.QueuedProductOrderStatus;
import com.memecommerce.order.contract.usecase.request.ConsumeProductOrderRequest;
import com.memecommerce.order.contract.usecase.request.PrepareOrderLineRequest;
import java.util.Optional;

public interface ProductOrderQueueApplicationServiceV1 {
  QueuedProductOrderStatus enqueue(PrepareOrderLineRequest request);
  Optional<QueuedProductOrderStatus> getStatus(String requestId, String orderedSub);
  void consume(ConsumeProductOrderRequest request);
}
