package com.memecommerce.payment.port.usecase.sqs.event;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Getter;

@Getter
public final class ConsumePaymentOutboxEvent {

  private final String outboxId;
  private final String orderId;
  private final String eventType;

  public ConsumePaymentOutboxEvent(
      String outboxId,
      String eventType,
      String orderId) {
    this.outboxId = ValidationAssert.requireNonBlank("outboxId", outboxId);
    this.eventType = EventType.from(eventType).getCode();
    this.orderId = ValidationAssert.requireNonBlank("orderId", orderId);
  }
}
