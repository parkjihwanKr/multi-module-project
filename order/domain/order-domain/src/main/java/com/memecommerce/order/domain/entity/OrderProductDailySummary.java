package com.memecommerce.order.domain.entity;

import java.time.Instant;

public final class OrderProductDailySummary {
  public static final String ID_PREFIX = "ORDER_PRODUCT_DAILY_SUMMARY#";

  private final String id;
  private final String productId;
  private final String aggregationDate;
  private final long paidCount;
  private final Instant createdAt;
  private final Instant updatedAt;

  private OrderProductDailySummary(Builder builder) {
    this.id = builder.id;
    this.productId = builder.productId;
    this.aggregationDate = builder.aggregationDate;
    this.paidCount = builder.paidCount;
    this.createdAt = builder.createdAt;
    this.updatedAt = builder.updatedAt;
  }

  public static Builder builder() {
    return new Builder();
  }

  public static String idOf(String productId, String aggregationDate) {
    return ID_PREFIX + productId + "#" + aggregationDate;
  }

  public String getId() {
    return id;
  }

  public String getProductId() {
    return productId;
  }

  public String getAggregationDate() {
    return aggregationDate;
  }

  public long getPaidCount() {
    return paidCount;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }

  public Instant getUpdatedAt() {
    return updatedAt;
  }

  public static final class Builder {
    private String id;
    private String productId;
    private String aggregationDate;
    private long paidCount;
    private Instant createdAt;
    private Instant updatedAt;

    private Builder() {}

    public Builder id(String id) {
      this.id = id;
      return this;
    }

    public Builder productId(String productId) {
      this.productId = productId;
      return this;
    }

    public Builder aggregationDate(String aggregationDate) {
      this.aggregationDate = aggregationDate;
      return this;
    }

    public Builder paidCount(long paidCount) {
      this.paidCount = paidCount;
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

    public OrderProductDailySummary build() {
      return new OrderProductDailySummary(this);
    }
  }
}
