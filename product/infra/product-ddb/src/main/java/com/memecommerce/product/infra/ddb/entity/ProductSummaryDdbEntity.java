package com.memecommerce.product.infra.ddb.entity;

import com.memecommerce.platform.aws.ddb.converter.InstantEpochMillisConverter;
import java.time.Instant;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbConvertedBy;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbImmutable;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbPartitionKey;

@DynamoDbImmutable(builder = ProductSummaryDdbEntity.Builder.class)
public final class ProductSummaryDdbEntity {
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

  private ProductSummaryDdbEntity(Builder builder) {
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

  @DynamoDbAttribute("activeCount")
  public int getActiveCount() {
    return activeCount;
  }

  @DynamoDbAttribute("onSaleCount")
  public int getOnSaleCount() {
    return onSaleCount;
  }

  @DynamoDbAttribute("comingSoonCount")
  public int getComingSoonCount() {
    return comingSoonCount;
  }

  @DynamoDbAttribute("soldOutCount")
  public int getSoldOutCount() {
    return soldOutCount;
  }

  @DynamoDbAttribute("reviewPendingCount")
  public int getReviewPendingCount() {
    return reviewPendingCount;
  }

  @DynamoDbAttribute("rejectedCount")
  public int getRejectedCount() {
    return rejectedCount;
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
    private int activeCount;
    private int onSaleCount;
    private int comingSoonCount;
    private int soldOutCount;
    private int reviewPendingCount;
    private int rejectedCount;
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

    public ProductSummaryDdbEntity build() {
      return new ProductSummaryDdbEntity(this);
    }
  }
}