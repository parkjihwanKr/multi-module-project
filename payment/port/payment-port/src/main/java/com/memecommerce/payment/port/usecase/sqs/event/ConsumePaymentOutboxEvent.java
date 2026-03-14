package com.memecommerce.payment.port.usecase.sqs.event;

import com.memecommerce.common.domain.DomainAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class ConsumePaymentOutboxEvent {

  private final String outboxId;
  private final String orderId;
  private final String idempotencyKey;
  private final String productId;
  private final long productQty;
  private final String eventType;

  @Builder
  private ConsumePaymentOutboxEvent(
      String outboxId, String orderId, String idempotencyKey,
      String productId, long productQty, String eventType) {

    DomainAssert.requireNonBlank("outboxId", outboxId);
    DomainAssert.requireNonBlank("orderId", orderId);
    DomainAssert.requireNonBlank("idempotencyKey", idempotencyKey);
    DomainAssert.requireNonBlank("productId", productId);

    if (productQty <= 0) {
      throw new IllegalArgumentException("productQty must be positive (productQty=" + productQty + ")");
    }

    EventType.from(eventType);

    this.outboxId = outboxId;
    this.orderId = orderId;
    this.idempotencyKey = idempotencyKey;
    this.productId = productId;
    this.productQty = productQty;
    this.eventType = eventType;
  }
}