package com.memecommerce.payment.port.usecase.query;

import com.memecommerce.payment.port.usecase.query.status.PaymentOutboxStatusPort;
import com.memecommerce.payment.port.usecase.result.PaymentOutboxResult;
import java.time.Instant;
import lombok.Builder;
import lombok.Getter;

/*
 * Outbox ?꾩껜瑜?泥섎━?섎뒗 Query
 * ex) paymentProcessorOutboxService#method(param : PaymentOutboxQuery) -> paymentOutboxRepository
 * */
@Getter
public final class PaymentOutboxQuery {
  private final String id;
  private final String eventType;
  private final PaymentOutboxStatusPort status;
  private final String paymentId;
  private final String targetType;
  private final String targetId;
  private final String orderId;
  private final String orderedSub;
  private final String idempotencyKey;
  private final Long ver;
  private final Instant createdAt;
  private final Instant updatedAt;

  @Builder
  private PaymentOutboxQuery(
      String id,
      String eventType,
      PaymentOutboxStatusPort status,
      String paymentId,
      String targetType,
      String targetId,
      String orderId,
      String orderedSub,
      String idempotencyKey,
      Long ver,
      Instant createdAt,
      Instant updatedAt) {
    this.id = id;
    this.eventType = eventType;
    this.status = status;
    this.paymentId = paymentId;
    this.targetType = targetType;
    this.targetId = targetId;
    this.orderId = orderId;
    this.orderedSub = orderedSub;
    this.idempotencyKey = idempotencyKey;
    this.ver = ver;
    this.createdAt = createdAt;
    this.updatedAt = updatedAt;
  }

  public static PaymentOutboxQuery of(
      String id,
      String eventType,
      PaymentOutboxStatusPort status,
      String paymentId,
      String targetType,
      String targetId,
      String orderId,
      String orderedSub,
      String idempotencyKey,
      Long ver,
      Instant createdAt,
      Instant updatedAt) {
    return PaymentOutboxQuery.builder()
        .id(id)
        .eventType(eventType)
        .status(status)
        .paymentId(paymentId)
        .targetType(targetType)
        .targetId(targetId)
        .orderId(orderId)
        .orderedSub(orderedSub)
        .idempotencyKey(idempotencyKey)
        .ver(ver)
        .createdAt(createdAt)
        .updatedAt(updatedAt)
        .build();
  }

  public static PaymentOutboxQuery from(PaymentOutboxResult result) {
    return PaymentOutboxQuery.of(
        result.getId(),
        result.getEventType(),
        result.getStatus(),
        result.getPaymentId(),
        result.getTargetType(),
        result.getTargetId(),
        result.getOrderId(),
        result.getOrderedSub(),
        result.getIdempotencyKey(),
        result.getVer(),
        result.getCreatedAt(),
        result.getUpdatedAt());
  }
}
