package com.memecommerce.payment.port.usecase.query;

import com.memecommerce.payment.port.usecase.query.status.PaymentOutboxStatusPort;
import java.time.Instant;
import lombok.Builder;
import lombok.Getter;

/*
 * Outbox 전체를 처리하는 Query
 * ex) paymentProcessorOutboxService#method(param : PaymentOutboxQuery) -> paymentOutboxRepository
 * */
@Getter
public final class PaymentOutboxQuery {
  private final String id;
  private final String eventType;
  private final PaymentOutboxStatusPort status;
  private final String orderId;
  private final Long ver;
  private final Instant createdAt;
  private final Instant updatedAt;

  @Builder
  private PaymentOutboxQuery(
      String id, String eventType, PaymentOutboxStatusPort status,
      String orderId, Long ver, Instant createdAt, Instant updatedAt){
    this.id = id;
    this.eventType = eventType;
    this.status = status;
    this.orderId = orderId;
    this.ver = ver;
    this.createdAt = createdAt;
    this.updatedAt = updatedAt;
  }
  public static PaymentOutboxQuery of(
      String id, String eventType, PaymentOutboxStatusPort status,
      String orderId, Long ver, Instant createdAt, Instant updatedAt) {
    return PaymentOutboxQuery.builder()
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