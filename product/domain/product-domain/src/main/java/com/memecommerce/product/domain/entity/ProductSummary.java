package com.memecommerce.product.domain.entity;

import java.time.Instant;

public final class ProductSummary {
  public static final String ID_PREFIX = "PRODUCT_SUMMARY#";

  private final String id;
  private final String userSub;
  private final int totalCount;
  private final Long viewCount;
  private final int activeCount;
  private final int onSaleCount;
  private final int comingSoonCount;
  private final int soldOutCount;
  private final int reviewPendingCount;
  private final int rejectedCount;
  private final int deletedCount;
  private final Instant createdAt;
  private final Instant updatedAt;

  private ProductSummary(Builder builder) {
    this.id = builder.id;
    this.userSub = builder.userSub;
    this.totalCount = builder.totalCount;
    this.viewCount = builder.viewCount;
    this.activeCount = builder.activeCount;
    this.onSaleCount = builder.onSaleCount;
    this.comingSoonCount = builder.comingSoonCount;
    this.soldOutCount = builder.soldOutCount;
    this.reviewPendingCount = builder.reviewPendingCount;
    this.rejectedCount = builder.rejectedCount;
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

  public Long getViewCount() {
    return viewCount;
  }

  public int getActiveCount() {
    return activeCount;
  }

  public int getOnSaleCount() {
    return onSaleCount;
  }

  public int getComingSoonCount() {
    return comingSoonCount;
  }

  public int getSoldOutCount() {
    return soldOutCount;
  }

  public int getReviewPendingCount() {
    return reviewPendingCount;
  }

  public int getRejectedCount() {
    return rejectedCount;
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
    private Long viewCount;
    private int activeCount;
    private int onSaleCount;
    private int comingSoonCount;
    private int soldOutCount;
    private int reviewPendingCount;
    private int rejectedCount;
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

    public Builder viewCount(Long viewCount) {
      this.viewCount = viewCount;
      return this;
    }

    public Builder activeCount(int activeCount) {
      this.activeCount = activeCount;
      return this;
    }

    public Builder onSaleCount(int onSaleCount) {
      this.onSaleCount = onSaleCount;
      return this;
    }

    public Builder comingSoonCount(int comingSoonCount) {
      this.comingSoonCount = comingSoonCount;
      return this;
    }

    public Builder soldOutCount(int soldOutCount) {
      this.soldOutCount = soldOutCount;
      return this;
    }

    public Builder reviewPendingCount(int reviewPendingCount) {
      this.reviewPendingCount = reviewPendingCount;
      return this;
    }

    public Builder rejectedCount(int rejectedCount) {
      this.rejectedCount = rejectedCount;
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

    public ProductSummary build() {
      return new ProductSummary(this);
    }
  }
}