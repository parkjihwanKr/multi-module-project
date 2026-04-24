package com.memecommerce.order.port.app;

import com.memecommerce.order.port.usecase.outbox.command.PublishOrderOutboxToQueueCommand;
import com.memecommerce.order.port.usecase.outbox.reqeust.ConsumeOrderOutboxRequest;

public interface OrderEventApplicationServiceV1 {
  void publishToQueue(PublishOrderOutboxToQueueCommand cmd);
  void consume(ConsumeOrderOutboxRequest cmd);
  void consumeRefund(ConsumeOrderOutboxRequest cmd);
}
