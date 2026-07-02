package com.memecommerce.order.port.event.service;

import com.memecommerce.order.port.event.usecase.command.ConsumeOrderOutboxCommand;
import com.memecommerce.order.port.event.usecase.message.OrderOutboxConsumeMessage;
import com.memecommerce.order.port.event.usecase.command.PublishOrderOutboxToQueueCommand;
import com.memecommerce.order.port.event.usecase.result.ConsumeOrderOutboxMessageResult;

public interface OrderOutboxProcessorServiceV1 {
  void publishToQueue(PublishOrderOutboxToQueueCommand cmd);
  void consume(ConsumeOrderOutboxCommand cmd);
  boolean tryMarkProcessing(String outboxId);
  void markDone(String outboxId);
  void markFailed(String outboxId, String reason);
  ConsumeOrderOutboxMessageResult convertToMessageResult(OrderOutboxConsumeMessage message);
  // void consume(SQSEvent event);
}
