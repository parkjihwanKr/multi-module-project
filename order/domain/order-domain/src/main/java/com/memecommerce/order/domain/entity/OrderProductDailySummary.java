package com.memecommerce.order.domain.entity;

import com.memecommerce.common.entity.InstantEpochMillisConverter;
import java.time.Instant;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbConvertedBy;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbImmutable;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbPartitionKey;

@DynamoDbImmutable(builder = OrderProductDailySummary.Builder.class)
public final class OrderProductDailySummary {
  public static final String ID_PREFIX = "ORDER_PRODUCT_DAILY_SUMMARY#";

  private final String id;
  private final String productId;
  private final String aggregationDate;
  private final long paidCount;
  private final Instant createdAt;
  private final Instant updatedAt;

  public OrderProductDailySummary(
      String id,
      String productId,
      String aggregationDate,
      long paidCount,
      Instant createdAt,
      Instant updatedAt) {
    this.id = id;
    this.productId = productId;
    this.aggregationDate = aggregationDate;
    this.paidCount = paidCount;
    this.createdAt = createdAt;
    this.updatedAt = updatedAt;
  }

  public static String idOf(String productId, String aggregationDate) {
    return ID_PREFIX + productId + "#" + aggregationDate;
  }

  @DynamoDbPartitionKey
  @DynamoDbAttribute("id")
  public String getId() {
    return id;
  }

  @DynamoDbAttribute("productId")
  public String getProductId() {
    return productId;
  }

  @DynamoDbAttribute("aggregationDate")
  public String getAggregationDate() {
    return aggregationDate;
  }

  @DynamoDbAttribute("paidCount")
  public long getPaidCount() {
    return paidCount;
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
    private String productId;
    private String aggregationDate;
    private long paidCount;
    private Instant createdAt;
    private Instant updatedAt;

    public Builder() {}

    public static Builder builder() {
      return new Builder();
    }

    public Builder id(String v) { this.id = v; return this; }
    public Builder productId(String v) { this.productId = v; return this; }
    public Builder aggregationDate(String v) { this.aggregationDate = v; return this; }
    public Builder paidCount(long v) { this.paidCount = v; return this; }
    public Builder createdAt(Instant v) { this.createdAt = v; return this; }
    public Builder updatedAt(Instant v) { this.updatedAt = v; return this; }

    public OrderProductDailySummary build() {
      return new OrderProductDailySummary(
          id, productId, aggregationDate, paidCount, createdAt, updatedAt);
    }
  }
}
