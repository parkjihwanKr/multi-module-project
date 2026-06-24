package com.memecommerce.order.infra.ddb.entity;

import com.memecommerce.platform.aws.ddb.converter.InstantEpochMillisConverter;
import java.time.Instant;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbConvertedBy;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbImmutable;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbPartitionKey;

@DynamoDbImmutable(builder = OrderProductDailySummaryDdbEntity.Builder.class)
public final class OrderProductDailySummaryDdbEntity {
  private final String id;
  private final String productId;
  private final String aggregationDate;
  private final long paidCount;
  private final Instant createdAt;
  private final Instant updatedAt;

  private OrderProductDailySummaryDdbEntity(Builder builder) {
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

    public OrderProductDailySummaryDdbEntity build() {
      return new OrderProductDailySummaryDdbEntity(this);
    }
  }
}