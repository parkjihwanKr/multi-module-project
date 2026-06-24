package com.memecommerce.promotion.infra.ddb.entity;

import com.memecommerce.platform.aws.ddb.converter.InstantEpochMillisConverter;
import java.time.Instant;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbConvertedBy;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbImmutable;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbPartitionKey;

@DynamoDbImmutable(builder = PromotionSummaryDdbEntity.Builder.class)
public final class PromotionSummaryDdbEntity {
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

  private PromotionSummaryDdbEntity(Builder builder) {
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

    public PromotionSummaryDdbEntity build() {
      return new PromotionSummaryDdbEntity(this);
    }
  }
}