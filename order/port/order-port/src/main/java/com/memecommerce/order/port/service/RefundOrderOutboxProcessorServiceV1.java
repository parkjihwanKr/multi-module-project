package com.memecommerce.order.port.service;

import com.memecommerce.order.port.usecase.outbox.command.OrderOutboxConsumeMessage;
import com.memecommerce.order.port.usecase.outbox.command.PublishOrderOutboxToQueueCommand;
import com.memecommerce.order.port.usecase.outbox.result.ConsumeOrderOutboxMessageResult;

public interface RefundOrderOutboxProcessorServiceV1 {
  void publishToQueue(PublishOrderOutboxToQueueCommand cmd);
  // void consume(ConsumeOrderOutboxCommand cmd);
  ConsumeOrderOutboxMessageResult convertToMessageResult(OrderOutboxConsumeMessage msg);
  /** 중복 소비/동시 소비 방지용 (조건부 UPDATE 등) */
  boolean tryMarkProcessing(String outboxId);
  void markDone(String orderId, String refundIdemKey, String outboxId);
  void markFailed(String outboxId, String reason);
}