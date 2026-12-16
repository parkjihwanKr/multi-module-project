package com.memecommerce.payment.contract.event;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Getter;

@Getter
public final class ConsumePaymentOutboxEvent {

  private final String outboxId;
  private final String paymentId;
  private final String targetType;
  private final String targetId;
  private final String orderId;
  private final String orderedSub;
  private final String idempotencyKey;
  private final String eventType;

  public ConsumePaymentOutboxEvent(
      String outboxId,
      String eventType,
      String paymentId,
      String targetType,
      String targetId,
      String orderId,
      String orderedSub,
      String idempotencyKey) {
    this.outboxId = ValidationAssert.requireNonBlank("outboxId", outboxId);
    this.eventType = EventType.from(eventType).getCode();
    this.paymentId = ValidationAssert.requireNonBlank("paymentId", paymentId);
    this.targetType = ValidationAssert.requireNonBlank("targetType", targetType);
    this.targetId = ValidationAssert.requireNonBlank("targetId", targetId);
    this.orderId = ValidationAssert.requireNonBlank("orderId", orderId);
    this.orderedSub = orderedSub;
    this.idempotencyKey = idempotencyKey;
  }
}
