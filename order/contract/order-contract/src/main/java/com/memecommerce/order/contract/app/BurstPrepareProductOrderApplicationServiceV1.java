package com.memecommerce.order.contract.app;

import com.memecommerce.order.contract.queue.QueuedProductOrderStatus;
import com.memecommerce.order.contract.usecase.request.PrepareOrderLineRequest;
import com.memecommerce.order.contract.usecase.response.PrepareOrderLineResponse;
import java.util.Optional;
import com.memecommerce.order.contract.usecase.request.ConsumeProductOrderRequest;

public interface BurstPrepareProductOrderApplicationServiceV1 {
  default void recoverPendingPublishes() {}
  QueuedProductOrderStatus enqueue(PrepareOrderLineRequest request);
  void consume(ConsumeProductOrderRequest request);
  Optional<QueuedProductOrderStatus> getStatus(String requestId, String orderedSub);
  PrepareOrderLineResponse prepare(PrepareOrderLineRequest request);
}
