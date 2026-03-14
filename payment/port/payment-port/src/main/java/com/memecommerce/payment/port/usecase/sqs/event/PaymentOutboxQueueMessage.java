package com.memecommerce.payment.port.usecase.sqs.event;

import com.memecommerce.payment.port.usecase.query.PaymentOutboxQuery;

public record PaymentOutboxQueueMessage(
    String outboxId,
    String eventType,
    String orderId
) {
  public static PaymentOutboxQueueMessage from(PaymentOutboxQuery q) {
    return new PaymentOutboxQueueMessage(
        q.getId(),
        q.getEventType(),
        q.getOrderId()
    );
  }
}