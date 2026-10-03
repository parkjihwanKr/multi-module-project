package com.memecommerce.order.contract.queue;

import java.util.Optional;

public interface ProductOrderQueuePort {
  QueuedProductOrderStatus enqueue(QueuedProductOrder order);

  Optional<QueuedProductOrderStatus> getStatus(String requestId, String orderedSub);

  void succeeded(String requestId, String orderedSub, String orderId);

  void failed(String requestId, String orderedSub, String errorCode);
}
