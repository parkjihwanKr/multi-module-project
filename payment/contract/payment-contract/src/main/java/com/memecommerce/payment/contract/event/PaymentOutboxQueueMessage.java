package com.memecommerce.payment.contract.event;

import com.memecommerce.common.contract.ValidationAssert;

public record PaymentOutboxQueueMessage(
    String outboxId,
    String eventType,
    String paymentId,
    String targetType,
    String targetId,
    String orderId
) {
  public PaymentOutboxQueueMessage {
    outboxId = ValidationAssert.requireNonBlank("outboxId", outboxId);
    eventType = EventType.from(eventType).getCode();
    paymentId = ValidationAssert.requireNonBlank("paymentId", paymentId);
    targetType = ValidationAssert.requireNonBlank("targetType", targetType);
    targetId = ValidationAssert.requireNonBlank("targetId", targetId);
    orderId = ValidationAssert.requireNonBlank("orderId", orderId);
  }

  public static PaymentOutboxQueueMessage of(
      String id, String eventType, String paymentId,
      String targetType, String targetId, String orderId) {
    return new PaymentOutboxQueueMessage(
        id, eventType, paymentId, targetType, targetId, orderId);
  }
}
