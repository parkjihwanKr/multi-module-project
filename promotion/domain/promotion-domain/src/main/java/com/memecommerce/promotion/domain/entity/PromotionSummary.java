package com.memecommerce.promotion.domain.entity;

import java.time.Instant;

public final class PromotionSummary {
  public static final String ID_PREFIX = "PROMOTION_SUMMARY#";

  private final String id;
  private final String userSub;
  private final int totalCount;
  private final Long viewCount;
  private final int paymentPendingCount;
  private final int draftSubmittedCount;
  private final int scheduledCount;
  private final int inProgressCount;
  private final int endedCount;
  private final int draftRejectedCount;
  private final int deletedCount;
  private final Instant createdAt;
  private final Instant updatedAt;

  private PromotionSummary(Builder builder) {
    this.id = builder.id;
    this.userSub = builder.userSub;
    this.totalCount = builder.totalCount;
    this.viewCount = builder.viewCount;
    this.paymentPendingCount = builder.paymentPendingCount;
    this.draftSubmittedCount = builder.draftSubmittedCount;
    this.scheduledCount = builder.scheduledCount;
    this.inProgressCount = builder.inProgressCount;
    this.endedCount = builder.endedCount;
    this.draftRejectedCount = builder.draftRejectedCount;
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

  public int getPaymentPendingCount() {
    return paymentPendingCount;
  }

  public int getDraftSubmittedCount() {
    return draftSubmittedCount;
  }

  public int getScheduledCount() {
    return scheduledCount;
  }

  public int getInProgressCount() {
    return inProgressCount;
  }

  public int getEndedCount() {
    return endedCount;
  }

  public int getDraftRejectedCount() {
    return draftRejectedCount;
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
    private int paymentPendingCount;
    private int draftSubmittedCount;
    private int scheduledCount;
    private int inProgressCount;
    private int endedCount;
    private int draftRejectedCount;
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

    public Builder paymentPendingCount(int paymentPendingCount) {
      this.paymentPendingCount = paymentPendingCount;
      return this;
    }

    public Builder draftSubmittedCount(int draftSubmittedCount) {
      this.draftSubmittedCount = draftSubmittedCount;
      return this;
    }

    public Builder scheduledCount(int scheduledCount) {
      this.scheduledCount = scheduledCount;
      return this;
    }

    public Builder inProgressCount(int inProgressCount) {
      this.inProgressCount = inProgressCount;
      return this;
    }

    public Builder endedCount(int endedCount) {
      this.endedCount = endedCount;
      return this;
    }

    public Builder draftRejectedCount(int draftRejectedCount) {
      this.draftRejectedCount = draftRejectedCount;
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

    public PromotionSummary build() {
      return new PromotionSummary(this);
    }
  }
}