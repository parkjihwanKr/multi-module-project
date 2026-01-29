package com.memecommerce.order.port.service;

import com.memecommerce.order.port.usecase.outbox.command.ConsumeOrderOutboxCommand;
import com.memecommerce.order.port.usecase.outbox.command.PublishOrderOutboxToQueueCommand;

public interface OrderOutboxProcessorServiceV1 {
  void publishToQueue(PublishOrderOutboxToQueueCommand cmd);
  void consume(ConsumeOrderOutboxCommand cmd);
  // void consume(SQSEvent event);
}
