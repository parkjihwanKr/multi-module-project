package com.memecommerce.reservation.infra.entity;

import com.memecommerce.platform.aws.ddb.converter.InstantEpochMillisConverter;
import com.memecommerce.reservation.domain.entity.InventoryReservationStatus;
import com.memecommerce.reservation.infra.converter.InventoryReservationStatusConverter;
import java.time.Instant;
import software.amazon.awssdk.enhanced.dynamodb.extensions.annotations.DynamoDbVersionAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbConvertedBy;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbImmutable;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSecondaryPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSecondarySortKey;

/**
 * InventoryReservation DynamoDB Entity
 *
 * 기본 테이블 키:
 * - PK: orderId
 *
 * TTL:
 * - ttl: epoch seconds
 *
 * GSI:
 * 1. ProductIdExpiresAtIndex
 *    - PK: productId
 *    - SK: expiresAt
 *
 * 2. StatusExpiresAtIndex
 *    - PK: status
 *    - SK: expiresAt
 */
@DynamoDbImmutable(builder = InventoryReservationDdbEntity.Builder.class)
public final class InventoryReservationDdbEntity {

  private final String orderId;
  private final String productId;
  private final Long quantity;
  private final InventoryReservationStatus status;

  private final Instant createdAt;
  private final Instant expiresAt;
  private final Instant updatedAt;
  private final Instant releasedAt;

  private final Long ttl;
  private final Long ver;

  private final String orderedSub;
  private final String idempotencyKey;

  private InventoryReservationDdbEntity(Builder builder) {
    this.orderId = builder.orderId;
    this.productId = builder.productId;
    this.quantity = builder.quantity;
    this.status = builder.status;
    this.createdAt = builder.createdAt;
    this.updatedAt = builder.updatedAt;
    this.expiresAt = builder.expiresAt;
    this.releasedAt = builder.releasedAt;
    this.ttl = builder.ttl != null
        ? builder.ttl
        : buildTtl(builder.expiresAt);
    this.ver = builder.ver;
    this.orderedSub = builder.orderedSub;
    this.idempotencyKey = builder.idempotencyKey;
  }

  private static Long buildTtl(Instant expiresAt) {
    if (expiresAt == null) {
      return null;
    }

    return expiresAt.getEpochSecond();
  }

  public static Builder builder() {
    return new Builder();
  }

  @DynamoDbPartitionKey
  @DynamoDbAttribute("orderId")
  public String getOrderId() {
    return orderId;
  }

  @DynamoDbAttribute("productId")
  @DynamoDbSecondaryPartitionKey(indexNames = { "ProductIdExpiresAtIndex" })
  public String getProductId() {
    return productId;
  }

  @DynamoDbAttribute("quantity")
  public Long getQuantity() {
    return quantity;
  }

  @DynamoDbAttribute("status")
  @DynamoDbConvertedBy(InventoryReservationStatusConverter.class)
  @DynamoDbSecondaryPartitionKey(indexNames = { "StatusExpiresAtIndex" })
  public InventoryReservationStatus getStatus() {
    return status;
  }

  @DynamoDbAttribute("createdAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  public Instant getCreatedAt() {
    return createdAt;
  }

  @DynamoDbAttribute("updatedAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  public Instant getUpdatedAt() {
    return updatedAt;
  }

  @DynamoDbAttribute("expiresAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  @DynamoDbSecondarySortKey(indexNames = {
      "ProductIdExpiresAtIndex",
      "StatusExpiresAtIndex"
  })
  public Instant getExpiresAt() {
    return expiresAt;
  }

  @DynamoDbAttribute("releasedAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  public Instant getReleasedAt() {
    return releasedAt;
  }

  @DynamoDbAttribute("ttl")
  public Long getTtl() {
    return ttl;
  }

  @DynamoDbVersionAttribute
  public Long getVer() {
    return ver;
  }

  @DynamoDbAttribute("orderedSub")
  public String getOrderedSub() {
    return orderedSub;
  }

  @DynamoDbAttribute("idempotencyKey")
  public String getIdempotencyKey() {
    return idempotencyKey;
  }

  public static final class Builder {
    private String orderId;
    private String productId;
    private Long quantity;
    private InventoryReservationStatus status;

    private Instant createdAt;
    private Instant updatedAt;
    private Instant expiresAt;
    private Instant releasedAt;

    private Long ttl;
    private Long ver;

    private String orderedSub;
    private String idempotencyKey;

    public Builder() {}

    public Builder orderId(String orderId) {
      this.orderId = orderId;
      return this;
    }

    public Builder productId(String productId) {
      this.productId = productId;
      return this;
    }

    public Builder quantity(Long quantity) {
      this.quantity = quantity;
      return this;
    }

    public Builder status(InventoryReservationStatus status) {
      this.status = status;
      return this;
    }

    public Builder createdAt(Instant createdAt) {
      this.createdAt = createdAt;
      return this;
    }

    public Builder updatedAt(Instant updatedAt) {
      this.updatedAt = updatedAt;
      return this;
    }

    public Builder expiresAt(Instant expiresAt) {
      this.expiresAt = expiresAt;
      return this;
    }

    public Builder releasedAt(Instant releasedAt) {
      this.releasedAt = releasedAt;
      return this;
    }

    public Builder ttl(Long ttl) {
      this.ttl = ttl;
      return this;
    }

    public Builder ver(Long ver) {
      this.ver = ver;
      return this;
    }

    public Builder orderedSub(String orderedSub) {
      this.orderedSub = orderedSub;
      return this;
    }

    public Builder idempotencyKey(String idempotencyKey) {
      this.idempotencyKey = idempotencyKey;
      return this;
    }

    public InventoryReservationDdbEntity build() {
      return new InventoryReservationDdbEntity(this);
    }
  }
}