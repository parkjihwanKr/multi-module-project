package com.memecommerce.order.domain.entity;

import java.time.Instant;

public final class OrderSummary {
  public static final String ID_PREFIX = "ORDER_SUMMARY#";

  private final String id;
  private final String userSub;
  private final int totalCount;
  private final int prepareCount;
  private final int paymentPendingCount;
  private final int paidCount;
  private final int shippingCount;
  private final int completedCount;
  private final int rejectedCount;
  private final int refundingCount;
  private final int cancelledCount;
  private final int refundedCount;
  private final int deletedCount;
  private final Instant createdAt;
  private final Instant updatedAt;

  private OrderSummary(Builder builder) {
    this.id = builder.id;
    this.userSub = builder.userSub;
    this.totalCount = builder.totalCount;
    this.prepareCount = builder.prepareCount;
    this.paymentPendingCount = builder.paymentPendingCount;
    this.paidCount = builder.paidCount;
    this.shippingCount = builder.shippingCount;
    this.completedCount = builder.completedCount;
    this.rejectedCount = builder.rejectedCount;
    this.refundingCount = builder.refundingCount;
    this.cancelledCount = builder.cancelledCount;
    this.refundedCount = builder.refundedCount;
    this.deletedCount = builder.deletedCount;
    this.createdAt = builder.createdAt;
    this.updatedAt = builder.updatedAt;
  }

  public static Builder builder() {
    return new Builder();
  }

  public static String idOf(String userSub) {
    return ID_PREFIX + userSub;
  }

  public String getId() {
    return id;
  }

  public String getUserSub() {
    return userSub;
  }

  public int getTotalCount() {
    return totalCount;
  }

  public int getPrepareCount() {
    return prepareCount;
  }

  public int getPaymentPendingCount() {
    return paymentPendingCount;
  }

  public int getPaidCount() {
    return paidCount;
  }

  public int getShippingCount() {
    return shippingCount;
  }

  public int getCompletedCount() {
    return completedCount;
  }

  public int getRejectedCount() {
    return rejectedCount;
  }

  public int getRefundingCount() {
    return refundingCount;
  }

  public int getCancelledCount() {
    return cancelledCount;
  }

  public int getRefundedCount() {
    return refundedCount;
  }

  public int getDeletedCount() {
    return deletedCount;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }

  public Instant getUpdatedAt() {
    return updatedAt;
  }

  public static final class Builder {
    private String id;
    private String userSub;
    private int totalCount;
    private int prepareCount;
    private int paymentPendingCount;
    private int paidCount;
    private int shippingCount;
    private int completedCount;
    private int rejectedCount;
    private int refundingCount;
    private int cancelledCount;
    private int refundedCount;
    private int deletedCount;
    private Instant createdAt;
    private Instant updatedAt;

    private Builder() {}

    public Builder id(String id) {
      this.id = id;
      return this;
    }

    public Builder userSub(String userSub) {
      this.userSub = userSub;
      return this;
    }

    public Builder totalCount(int totalCount) {
      this.totalCount = totalCount;
      return this;
    }

    public Builder prepareCount(int prepareCount) {
      this.prepareCount = prepareCount;
      return this;
    }

    public Builder paymentPendingCount(int paymentPendingCount) {
      this.paymentPendingCount = paymentPendingCount;
      return this;
    }

    public Builder paidCount(int paidCount) {
      this.paidCount = paidCount;
      return this;
    }

    public Builder shippingCount(int shippingCount) {
      this.shippingCount = shippingCount;
      return this;
    }

    public Builder completedCount(int completedCount) {
      this.completedCount = completedCount;
      return this;
    }

    public Builder rejectedCount(int rejectedCount) {
      this.rejectedCount = rejectedCount;
      return this;
    }

    public Builder refundingCount(int refundingCount) {
      this.refundingCount = refundingCount;
      return this;
    }

    public Builder cancelledCount(int cancelledCount) {
      this.cancelledCount = cancelledCount;
      return this;
    }

    public Builder refundedCount(int refundedCount) {
      this.refundedCount = refundedCount;
      return this;
    }

    public Builder deletedCount(int deletedCount) {
      this.deletedCount = deletedCount;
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

    public OrderSummary build() {
      return new OrderSummary(this);
    }
  }
}
