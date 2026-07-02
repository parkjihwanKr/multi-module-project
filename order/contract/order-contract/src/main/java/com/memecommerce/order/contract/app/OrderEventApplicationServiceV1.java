package com.memecommerce.order.contract.app;

import com.memecommerce.order.contract.usecase.sqs.request.PublishOrderOutboxToQueueRequest;
import com.memecommerce.order.contract.usecase.sqs.request.ConsumeOrderOutboxRequest;

public interface OrderEventApplicationServiceV1 {
  void publishToQueue(PublishOrderOutboxToQueueRequest request);
  void consume(ConsumeOrderOutboxRequest request);
}
