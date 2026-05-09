package com.memecommerce.payment.port.usecase.result;

import com.memecommerce.payment.port.usecase.query.status.PaymentOutboxStatusPort;
import java.time.Instant;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class PaymentOutboxResult {
  private final String id;
  private final String eventType;
  private final PaymentOutboxStatusPort status;
  private final String orderId;
  private final Long ver;
  private final Instant createdAt;
  private final Instant updatedAt;

  @Builder
  private PaymentOutboxResult(
      String id,
      String eventType,
      PaymentOutboxStatusPort status,
      String orderId,
      Long ver,
      Instant createdAt,
      Instant updatedAt) {
    this.id = id;
    this.eventType = eventType;
    this.status = status;
    this.orderId = orderId;
    this.ver = ver;
    this.createdAt = createdAt;
    this.updatedAt = updatedAt;
  }

  public static PaymentOutboxResult of(
      String id,
      String eventType,
      PaymentOutboxStatusPort status,
      String orderId,
      Long ver,
      Instant createdAt,
      Instant updatedAt) {
    return PaymentOutboxResult.builder()
        .id(id)
        .eventType(eventType)
        .status(status)
        .orderId(orderId)
        .ver(ver)
        .createdAt(createdAt)
        .updatedAt(updatedAt)
        .build();
  }
}
