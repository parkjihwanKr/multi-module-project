package com.memecommerce.order.port.service;

import com.memecommerce.order.port.usecase.outbox.reqeust.ConsumeOrderOutboxRequest;
import com.memecommerce.order.port.usecase.outbox.command.OrderOutboxConsumeMessage;
import com.memecommerce.order.port.usecase.outbox.command.PublishOrderOutboxToQueueCommand;
import com.memecommerce.order.port.usecase.outbox.result.ConsumeOrderOutboxMessageResult;

public interface OrderOutboxProcessorServiceV1 {
  void publishToQueue(PublishOrderOutboxToQueueCommand cmd);
  void consume(ConsumeOrderOutboxRequest cmd);
  boolean tryMarkProcessing(String outboxId);
  void markDone(String outboxId);
  void markFailed(String outboxId, String reason);
  ConsumeOrderOutboxMessageResult convertToMessageResult(OrderOutboxConsumeMessage message);
  // void consume(SQSEvent event);
}
