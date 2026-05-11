package com.memecommerce.payment.infra.outbox;

import com.memecommerce.common.entity.InstantEpochMillisConverter;
import com.memecommerce.common.domain.DomainAssert;
import java.time.Instant;
import java.util.UUID;
import software.amazon.awssdk.enhanced.dynamodb.extensions.annotations.DynamoDbVersionAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbConvertedBy;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbImmutable;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSecondaryPartitionKey;

@DynamoDbImmutable(builder = PaymentOutbox.Builder.class)
public final class PaymentOutbox {
  private final String id;                // HASH key UUID
  private final PaymentOutboxEventType eventType;
  private final PaymentOutboxStatus status;
  private final Instant createdAt;
  private final Instant updatedAt;
  private final Long ver;
  private final String paymentId;
  private final String targetType;
  private final String targetId;
  private final String orderId;

  @DynamoDbPartitionKey
  @DynamoDbAttribute("id")
  public String getId() { return id; }

  @DynamoDbAttribute("eventType")
  @DynamoDbConvertedBy(PaymentOutboxEventTypeConverter.class)
  public PaymentOutboxEventType getEventType() { return eventType; }

  @DynamoDbAttribute("status")
  @DynamoDbConvertedBy(PaymentOutboxStatusConverter.class)
  public PaymentOutboxStatus getStatus() { return status; }

  @DynamoDbAttribute("createdAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  public Instant getCreatedAt() { return createdAt; }

  @DynamoDbAttribute("updatedAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  public Instant getUpdatedAt() { return updatedAt; }

  @DynamoDbVersionAttribute
  public Long getVer() { return ver; }

  @DynamoDbAttribute("paymentId")
  public String getPaymentId() { return paymentId; }

  @DynamoDbAttribute("targetType")
  public String getTargetType() { return targetType; }

  @DynamoDbAttribute("targetId")
  public String getTargetId() { return targetId; }

  @DynamoDbAttribute("orderId")
  @DynamoDbSecondaryPartitionKey(indexNames = {"orderIdIndex"})
  public String getOrderId() { return orderId; }


  // Command 처리가 없기에, ArgConstructor의 최소 조건을 Entity 안에서 처리
  public PaymentOutbox(
      String id, PaymentOutboxEventType eventType, PaymentOutboxStatus status,
      Instant createdAt, Instant updatedAt, Long ver,
      String paymentId, String targetType, String targetId, String orderId) {
    DomainAssert.requireNonBlank("id", id);
    DomainAssert.requireNonNull("eventType", eventType);
    DomainAssert.requireNonNull("status", status);
    DomainAssert.requireNonNull("createdAt", createdAt);
    DomainAssert.requireNonNull("updatedAt", updatedAt);
    DomainAssert.requireNonBlank("orderId", orderId);
    DomainAssert.requireNonBlank("paymentId", paymentId);
    DomainAssert.requireNonBlank("targetType", targetType);
    DomainAssert.requireNonBlank("targetId", targetId);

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
  }

  public static PaymentOutbox newPaymentConfirmed(
      String paymentId, String targetType, String targetId) {
    DomainAssert.requireNonBlank("paymentId", paymentId);
    DomainAssert.requireNonBlank("targetType", targetType);
    DomainAssert.requireNonBlank("targetId", targetId);
    String orderId = "ORDER".equals(targetType) ? targetId : targetId;
    DomainAssert.requireNonBlank("orderId", orderId);
    Instant now = Instant.now();
    String id = UUID.randomUUID().toString();

    return Builder.builder()
        .id(id)
        .eventType(PaymentOutboxEventType.PAYMENT_CONFIRMED)
        .status(PaymentOutboxStatus.PENDING)
        .createdAt(now)
        .updatedAt(now)
        .paymentId(paymentId)
        .targetType(targetType)
        .targetId(targetId)
        .orderId(orderId)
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

    public Builder id(String v) { this.id = v; return this; }
    public Builder eventType(PaymentOutboxEventType v) { this.eventType = v; return this; }
    public Builder status(PaymentOutboxStatus v) { this.status = v; return this; }
    public Builder createdAt(Instant v) { this.createdAt = v; return this; }
    public Builder updatedAt(Instant v) { this.updatedAt = v; return this; }
    public Builder ver(Long v) { this.ver = v; return this; }
    public Builder paymentId(String v) { this.paymentId = v; return this; }
    public Builder targetType(String v) { this.targetType = v; return this; }
    public Builder targetId(String v) { this.targetId = v; return this; }
    public Builder orderId(String v) { this.orderId = v; return this; }

    public static Builder builder() { return new Builder(); }

    public PaymentOutbox build() {
      return new PaymentOutbox(
          id, eventType, status, createdAt, updatedAt, ver,
          paymentId, targetType, targetId, orderId
      );
    }
  }
}
