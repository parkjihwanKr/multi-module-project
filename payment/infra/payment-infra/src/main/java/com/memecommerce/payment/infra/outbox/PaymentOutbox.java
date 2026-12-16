package com.memecommerce.payment.infra.outbox;

import java.time.Instant;
import java.util.UUID;

public final class PaymentOutbox {
  private final String id; // HASH key UUID
  private final PaymentOutboxEventType eventType;
  private final PaymentOutboxStatus status;
  private final Instant createdAt;
  private final Instant updatedAt;
  private final Long ver;
  private final String paymentId;
  private final String targetType;
  private final String targetId;
  private final String orderId;
  private final String orderedSub;
  private final String idempotencyKey;

  public String getId() {
    return id;
  }

  public PaymentOutboxEventType getEventType() {
    return eventType;
  }

  public PaymentOutboxStatus getStatus() {
    return status;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }

  public Instant getUpdatedAt() {
    return updatedAt;
  }

  public Long getVer() {
    return ver;
  }

  public String getPaymentId() {
    return paymentId;
  }

  public String getTargetType() {
    return targetType;
  }

  public String getTargetId() {
    return targetId;
  }

  public String getOrderId() {
    return orderId;
  }

  public String getOrderedSub() {
    return orderedSub;
  }

  public String getIdempotencyKey() {
    return idempotencyKey;
  }

  // Command 처리가 없기에, ArgConstructor의 최소 조건을 Entity 안에서 처리
  public PaymentOutbox(
      String id,
      PaymentOutboxEventType eventType,
      PaymentOutboxStatus status,
      Instant createdAt,
      Instant updatedAt,
      Long ver,
      String paymentId,
      String targetType,
      String targetId,
      String orderId,
      String orderedSub,
      String idempotencyKey) {
    this.id = id;
    this.eventType = eventType;
    this.status = status;
    this.createdAt = createdAt;
    this.updatedAt = updatedAt;
    this.ver = ver;
    this.paymentId = paymentId;
    this.targetType = targetType;
    this.targetId = targetId;
    this.orderId = orderId;
    this.orderedSub = orderedSub;
    this.idempotencyKey = idempotencyKey;
  }

  public static PaymentOutbox newPaymentConfirmed(
      String paymentId, String targetType, String targetId, Instant now) {
    return newOutbox(
        PaymentOutboxEventType.PAYMENT_CONFIRMED,
        paymentId,
        targetType,
        targetId,
        targetId,
        null,
        null,
        now);
  }

  public static PaymentOutbox newPaymentConfirmed(
      String paymentId,
      String targetType,
      String targetId,
      String orderId,
      String orderedSub,
      String idempotencyKey,
      Instant now) {
    return newOutbox(
        PaymentOutboxEventType.PAYMENT_CONFIRMED,
        paymentId,
        targetType,
        targetId,
        orderId,
        orderedSub,
        idempotencyKey,
        now);
  }

  public static PaymentOutbox newPaymentRefundRequested(
      String paymentId, String targetType, String targetId, Instant now) {
    return newOutbox(
        PaymentOutboxEventType.PAYMENT_REFUND_REQUESTED,
        paymentId,
        targetType,
        targetId,
        targetId,
        null,
        null,
        now);
  }

  public static PaymentOutbox newOrderRefundCompleted(
      String paymentId,
      String targetType,
      String targetId,
      String orderId,
      String orderedSub,
      String idempotencyKey,
      Instant now) {
    return newOutbox(
        PaymentOutboxEventType.ORDER_REFUND_COMPLETED,
        paymentId,
        targetType,
        targetId,
        orderId,
        orderedSub,
        idempotencyKey,
        now);
  }

  public static PaymentOutbox newPaymentRefundRequested(
      String paymentId,
      String targetType,
      String targetId,
      String orderId,
      String orderedSub,
      String idempotencyKey,
      Instant now) {
    return newOutbox(
        PaymentOutboxEventType.PAYMENT_REFUND_REQUESTED,
        paymentId,
        targetType,
        targetId,
        orderId,
        orderedSub,
        idempotencyKey,
        now);
  }

  private static PaymentOutbox newOutbox(
      PaymentOutboxEventType eventType,
      String paymentId,
      String targetType,
      String targetId,
      String orderId,
      String orderedSub,
      String idempotencyKey,
      Instant now) {
    java.util.Objects.requireNonNull(now, "Outbox 생성 시각은 필수입니다.");
    String id =
        "ORDER".equals(targetType)
            ? eventType.name() + "#" + paymentId
            : UUID.randomUUID().toString();

    return Builder.builder()
        .id(id)
        .eventType(eventType)
        .status(PaymentOutboxStatus.PENDING)
        .createdAt(now)
        .updatedAt(now)
        .paymentId(paymentId)
        .targetType(targetType)
        .targetId(targetId)
        .orderId(orderId)
        .orderedSub(orderedSub)
        .idempotencyKey(idempotencyKey)
        .build();
  }

  public static final class Builder {
    private String id;
    private PaymentOutboxEventType eventType;
    private PaymentOutboxStatus status;
    private Instant createdAt;
    private Instant updatedAt;
    private Long ver;
    private String paymentId;
    private String targetType;
    private String targetId;
    private String orderId;
    private String orderedSub;
    private String idempotencyKey;

    public Builder id(String v) {
      this.id = v;
      return this;
    }

    public Builder eventType(PaymentOutboxEventType v) {
      this.eventType = v;
      return this;
    }

    public Builder status(PaymentOutboxStatus v) {
      this.status = v;
      return this;
    }

    public Builder createdAt(Instant v) {
      this.createdAt = v;
      return this;
    }

    public Builder updatedAt(Instant v) {
      this.updatedAt = v;
      return this;
    }

    public Builder ver(Long v) {
      this.ver = v;
      return this;
    }

    public Builder paymentId(String v) {
      this.paymentId = v;
      return this;
    }

    public Builder targetType(String v) {
      this.targetType = v;
      return this;
    }

    public Builder targetId(String v) {
      this.targetId = v;
      return this;
    }

    public Builder orderId(String v) {
      this.orderId = v;
      return this;
    }

    public Builder orderedSub(String v) {
      this.orderedSub = v;
      return this;
    }

    public Builder idempotencyKey(String v) {
      this.idempotencyKey = v;
      return this;
    }

    public static Builder builder() {
      return new Builder();
    }

    public PaymentOutbox build() {
      return new PaymentOutbox(
          id,
          eventType,
          status,
          createdAt,
          updatedAt,
          ver,
          paymentId,
          targetType,
          targetId,
          orderId,
          orderedSub,
          idempotencyKey);
    }
  }
}
