package com.memecommerce.reservation.domain.entity;

import java.time.Instant;

/**
 * InventoryReservation 도메인 엔티티
 *
 * DynamoDB 저장 구조, GSI, TTL 매핑 책임은 infra 계층의
 * InventoryReservationDdbEntity가 가진다.
 */
public final class InventoryReservation {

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

  private InventoryReservation(Builder builder) {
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

  public String getOrderId() {
    return orderId;
  }

  public String getInventoryId() { return productId; }
  public String getBaseProductId() { return productId == null ? null : productId.split("#", -1)[0]; }
  public String getTargetItemColor() {
    String[] parts = productId == null ? new String[0] : productId.split("#", -1);
    return parts.length == 3 ? parts[1] : null;
  }
  public String getTargetItemSize() {
    String[] parts = productId == null ? new String[0] : productId.split("#", -1);
    return parts.length == 3 ? parts[2] : null;
  }

  public String getProductId() {
    return productId;
  }

  public Long getQuantity() {
    return quantity;
  }

  public InventoryReservationStatus getStatus() {
    return status;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }

  public Instant getExpiresAt() {
    return expiresAt;
  }

  public Instant getUpdatedAt() {
    return updatedAt;
  }

  public Instant getReleasedAt() {
    return releasedAt;
  }

  public Long getTtl() {
    return ttl;
  }

  public Long getVer() {
    return ver;
  }

  public String getOrderedSub() {
    return orderedSub;
  }

  public String getIdempotencyKey() {
    return idempotencyKey;
  }

  public Builder toBuilder() {
    return builder()
        .orderId(orderId)
        .productId(productId)
        .quantity(quantity)
        .status(status)
        .createdAt(createdAt)
        .updatedAt(updatedAt)
        .expiresAt(expiresAt)
        .releasedAt(releasedAt)
        .ttl(ttl)
        .ver(ver)
        .orderedSub(orderedSub)
        .idempotencyKey(idempotencyKey);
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

    private Builder() {}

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

    public InventoryReservation build() {
      return new InventoryReservation(this);
    }
  }
}
