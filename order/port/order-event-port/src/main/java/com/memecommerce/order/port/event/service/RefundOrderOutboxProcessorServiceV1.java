package com.memecommerce.order.port.event.service;

import com.memecommerce.order.port.event.usecase.command.PublishOrderOutboxToQueueCommand;
import com.memecommerce.order.port.event.usecase.message.OrderOutboxConsumeMessage;
import com.memecommerce.order.port.event.usecase.result.ConsumeOrderOutboxMessageResult;

public interface RefundOrderOutboxProcessorServiceV1 {
  void publishToQueue(PublishOrderOutboxToQueueCommand cmd);
  ConsumeOrderOutboxMessageResult convertToMessageResult(OrderOutboxConsumeMessage msg);
  boolean tryMarkProcessing(String outboxId);
  void markDone(String orderId, String refundIdemKey, String outboxId);
  void markFailed(String outboxId, String reason);
}