package com.memecommerce.order.port.service;

import com.memecommerce.order.port.usecase.outbox.command.OrderOutboxConsumeMessage;
import com.memecommerce.order.port.usecase.outbox.command.PublishOrderOutboxToQueueCommand;
import com.memecommerce.order.port.usecase.outbox.result.ConsumeOrderOutboxMessageResult;

public interface RefundOrderOutboxProcessorServiceV1 {
  void publishToQueue(PublishOrderOutboxToQueueCommand cmd);
  // void consume(ConsumeOrderOutboxCommand cmd);
  ConsumeOrderOutboxMessageResult convertToMessageResult(OrderOutboxConsumeMessage msg);
  /** 以묐났 ?뚮퉬/?숈떆 ?뚮퉬 諛⑹???(議곌굔遺 UPDATE ?? */
  boolean tryMarkProcessing(String outboxId);
  void markDone(String orderId, String refundIdemKey, String outboxId);
  void markFailed(String outboxId, String reason);
}