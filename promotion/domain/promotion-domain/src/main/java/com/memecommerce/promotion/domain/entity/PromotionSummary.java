package com.memecommerce.promotion.domain.entity;

import com.memecommerce.common.entity.InstantEpochMillisConverter;
import java.time.Instant;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbConvertedBy;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbImmutable;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbPartitionKey;

@DynamoDbImmutable(builder = PromotionSummary.Builder.class)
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

  public PromotionSummary(
      String id, String userSub, int totalCount, Long viewCount, int paymentPendingCount,
      int draftSubmittedCount, int scheduledCount, int inProgressCount, int endedCount,
      int draftRejectedCount, int deletedCount,
      Instant createdAt, Instant updatedAt) {
    this.id = id;
    this.userSub = userSub;
    this.totalCount = totalCount;
    this.viewCount = viewCount;
    this.paymentPendingCount = paymentPendingCount;
    this.draftSubmittedCount = draftSubmittedCount;
    this.scheduledCount = scheduledCount;
    this.inProgressCount = inProgressCount;
    this.endedCount = endedCount;
    this.draftRejectedCount = draftRejectedCount;
    this.deletedCount = deletedCount;
    this.createdAt = createdAt;
    this.updatedAt = updatedAt;
  }

  public static String idOf(String sub) {
    return ID_PREFIX + sub;
  }

  @DynamoDbPartitionKey
  @DynamoDbAttribute("id")
  public String getId() {
    return id;
  }

  @DynamoDbAttribute("userSub")
  public String getUserSub() {
    return userSub;
  }

  @DynamoDbAttribute("totalCount")
  public int getTotalCount() {
    return totalCount;
  }

  @DynamoDbAttribute("viewCount")
  public Long getViewCount() {
    return viewCount;
  }

  @DynamoDbAttribute("paymentPendingCount")
  public int getPaymentPendingCount() {
    return paymentPendingCount;
  }

  @DynamoDbAttribute("draftSubmittedCount")
  public int getDraftSubmittedCount() {
    return draftSubmittedCount;
  }

  @DynamoDbAttribute("scheduledCount")
  public int getScheduledCount() {
    return scheduledCount;
  }

  @DynamoDbAttribute("inProgressCount")
  public int getInProgressCount() {
    return inProgressCount;
  }

  @DynamoDbAttribute("endedCount")
  public int getEndedCount() {
    return endedCount;
  }

  @DynamoDbAttribute("draftRejectedCount")
  public int getDraftRejectedCount() {
    return draftRejectedCount;
  }

  @DynamoDbAttribute("deletedCount")
  public int getDeletedCount() {
    return deletedCount;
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

    public Builder() {}

    public static Builder builder() {
      return new Builder();
    }

    public Builder id(String v) { this.id = v; return this; }
    public Builder userSub(String v) { this.userSub = v; return this; }
    public Builder totalCount(int v) { this.totalCount = v; return this; }
    public Builder viewCount(Long v) { this.viewCount = v; return this; }
    public Builder paymentPendingCount(int v) { this.paymentPendingCount = v; return this; }
    public Builder draftSubmittedCount(int v) { this.draftSubmittedCount = v; return this; }
    public Builder scheduledCount(int v) { this.scheduledCount = v; return this; }
    public Builder inProgressCount(int v) { this.inProgressCount = v; return this; }
    public Builder endedCount(int v) { this.endedCount = v; return this; }
    public Builder draftRejectedCount(int v) { this.draftRejectedCount = v; return this; }
    public Builder deletedCount(int v) { this.deletedCount = v; return this; }
    public Builder createdAt(Instant v) { this.createdAt = v; return this; }
    public Builder updatedAt(Instant v) { this.updatedAt = v; return this; }

    public PromotionSummary build() {
      return new PromotionSummary(
          id, userSub, totalCount, viewCount,
          paymentPendingCount, draftSubmittedCount, scheduledCount, inProgressCount, endedCount,
          draftRejectedCount, deletedCount,
          createdAt, updatedAt);
    }
  }
}
