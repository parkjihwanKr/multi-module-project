package com.memecommerce.product.domain.entity;

import com.memecommerce.common.entity.InstantEpochMillisConverter;
import java.time.Instant;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbConvertedBy;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbImmutable;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbPartitionKey;

@DynamoDbImmutable(builder = ProductSummary.Builder.class)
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

  public ProductSummary(
      String id, String userSub, int totalCount, Long viewCount, int activeCount,
      int onSaleCount, int comingSoonCount, int soldOutCount, int reviewPendingCount,
      int rejectedCount, int deletedCount, Instant createdAt, Instant updatedAt) {
    this.id = id;
    this.userSub = userSub;
    this.totalCount = totalCount;
    this.viewCount = viewCount;
    this.activeCount = activeCount;
    this.onSaleCount = onSaleCount;
    this.comingSoonCount = comingSoonCount;
    this.soldOutCount = soldOutCount;
    this.reviewPendingCount = reviewPendingCount;
    this.rejectedCount = rejectedCount;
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

    public static Builder builder() {
      return new Builder();
    }

    public Builder id(String v) { this.id = v; return this; }
    public Builder userSub(String v) { this.userSub = v; return this; }
    public Builder totalCount(int v) { this.totalCount = v; return this; }
    public Builder viewCount(Long v) { this.viewCount = v; return this; }
    public Builder activeCount(int v) { this.activeCount = v; return this; }
    public Builder onSaleCount(int v) { this.onSaleCount = v; return this; }
    public Builder comingSoonCount(int v) { this.comingSoonCount = v; return this; }
    public Builder soldOutCount(int v) { this.soldOutCount = v; return this; }
    public Builder reviewPendingCount(int v) { this.reviewPendingCount = v; return this; }
    public Builder rejectedCount(int v) { this.rejectedCount = v; return this; }
    public Builder deletedCount(int v) { this.deletedCount = v; return this; }
    public Builder createdAt(Instant v) { this.createdAt = v; return this; }
    public Builder updatedAt(Instant v) { this.updatedAt = v; return this; }

    public ProductSummary build() {
      return new ProductSummary(
          id, userSub, totalCount, viewCount,
          activeCount, onSaleCount, comingSoonCount, soldOutCount,
          reviewPendingCount, rejectedCount, deletedCount,
          createdAt, updatedAt);
    }
  }
}
