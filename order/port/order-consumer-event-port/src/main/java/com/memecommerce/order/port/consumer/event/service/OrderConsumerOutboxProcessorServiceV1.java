package com.memecommerce.order.port.consumer.event.service;

import com.memecommerce.order.port.consumer.event.usecase.message.OrderOutboxConsumeCommandMessage;
import com.memecommerce.order.port.consumer.event.usecase.result.ConsumeOrderOutboxMessageResult;

public interface OrderConsumerOutboxProcessorServiceV1 {
  ConsumeOrderOutboxMessageResult convertToMessageResult(OrderOutboxConsumeCommandMessage message);

  boolean tryMarkProcessing(String outboxId);

  void markDone(String outboxId);

  void expireLineOrder(String orderId);

  void markExpiryDone(String outboxId);

  void markFailed(String outboxId, String reason);

  void markStatusIfAwaitingPayment(String orderId, String nextStatus);

  void createPaymentPendingOrder(ConsumeOrderOutboxMessageResult messageResult);
}
