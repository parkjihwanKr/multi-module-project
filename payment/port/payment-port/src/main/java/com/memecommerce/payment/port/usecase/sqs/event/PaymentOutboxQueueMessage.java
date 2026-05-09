package com.memecommerce.payment.port.usecase.sqs.event;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.payment.port.usecase.query.PaymentOutboxQuery;

public record PaymentOutboxQueueMessage(
    String outboxId,
    String eventType,
    String orderId
) {
  public PaymentOutboxQueueMessage {
    outboxId = ValidationAssert.requireNonBlank("outboxId", outboxId);
    eventType = EventType.from(eventType).getCode();
    orderId = ValidationAssert.requireNonBlank("orderId", orderId);
  }

  public static PaymentOutboxQueueMessage from(PaymentOutboxQuery q) {
    ValidationAssert.requireNonNull("q", q);
    return new PaymentOutboxQueueMessage(
        q.getId(),
        q.getEventType(),
        q.getOrderId()
    );
  }
}
