package com.memecommerce.order.port.service.prepare;

import com.memecommerce.order.contract.queue.QueuedProductOrder;
import com.memecommerce.order.contract.usecase.request.PrepareOrderLineRequest;

public interface ProductOrderMessageServiceV1 {
  QueuedProductOrder readMessage(String messageBody);
  PrepareOrderLineRequest toRequest(QueuedProductOrder order);
}
