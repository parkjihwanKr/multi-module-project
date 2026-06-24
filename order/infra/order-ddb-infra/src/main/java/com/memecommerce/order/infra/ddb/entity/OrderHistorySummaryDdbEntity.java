package com.memecommerce.order.infra.ddb.entity;

import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.entity.OrderType;
import com.memecommerce.order.infra.ddb.converter.OrderStatusConverter;
import com.memecommerce.order.infra.ddb.converter.OrderTypeConverter;
import com.memecommerce.platform.aws.ddb.converter.InstantEpochMillisConverter;
import java.math.BigDecimal;
import java.time.Instant;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbConvertedBy;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbImmutable;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSecondaryPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSecondarySortKey;

@DynamoDbImmutable(builder = OrderHistorySummaryDdbEntity.Builder.class)
public final class OrderHistorySummaryDdbEntity {
  public static final String ORDERED_SUB_CREATED_AT_INDEX = "orderedSubCreatedAtIndex";

  private final String id;
  private final String orderedSub;
  private final OrderType orderType;
  private final String targetId;
  private final String itemName;
  private final String itemCoverImageKey;
  private final OrderStatus status;
  private final BigDecimal totalPrice;
  private final Long quantity;
  private final Instant createdAt;
  private final Instant paidAt;
  private final Instant updatedAt;

  private OrderHistorySummaryDdbEntity(Builder builder) {
    this.id = builder.id;
    this.orderedSub = builder.orderedSub;
    this.orderType = builder.orderType == null ? OrderType.PRODUCT : builder.orderType;
    this.targetId = builder.targetId;
    this.itemName = builder.itemName;
    this.itemCoverImageKey = builder.itemCoverImageKey;
    this.status = builder.status;
    this.totalPrice = builder.totalPrice;
    this.quantity = builder.quantity;
    this.createdAt = builder.createdAt;
    this.paidAt = builder.paidAt;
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

  @DynamoDbAttribute("orderedSub")
  @DynamoDbSecondaryPartitionKey(indexNames = ORDERED_SUB_CREATED_AT_INDEX)
  public String getOrderedSub() {
    return orderedSub;
  }

  @DynamoDbAttribute("orderType")
  @DynamoDbConvertedBy(OrderTypeConverter.class)
  public OrderType getOrderType() {
    return orderType == null ? OrderType.PRODUCT : orderType;
  }

  @DynamoDbAttribute("targetId")
  public String getTargetId() {
    return targetId;
  }

  @DynamoDbAttribute("itemName")
  public String getItemName() {
    return itemName;
  }

  @DynamoDbAttribute("itemCoverImageKey")
  public String getItemCoverImageKey() {
    return itemCoverImageKey;
  }

  @DynamoDbAttribute("status")
  @DynamoDbConvertedBy(OrderStatusConverter.class)
  public OrderStatus getStatus() {
    return status;
  }

  @DynamoDbAttribute("totalPrice")
  public BigDecimal getTotalPrice() {
    return totalPrice;
  }

  @DynamoDbAttribute("quantity")
  public Long getQuantity() {
    return quantity;
  }

  @DynamoDbAttribute("createdAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  @DynamoDbSecondarySortKey(indexNames = ORDERED_SUB_CREATED_AT_INDEX)
  public Instant getCreatedAt() {
    return createdAt;
  }

  @DynamoDbAttribute("paidAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  public Instant getPaidAt() {
    return paidAt;
  }

  @DynamoDbAttribute("updatedAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  public Instant getUpdatedAt() {
    return updatedAt;
  }

  public static final class Builder {
    private String id;
    private String orderedSub;
    private OrderType orderType = OrderType.PRODUCT;
    private String targetId;
    private String itemName;
    private String itemCoverImageKey;
    private OrderStatus status;
    private BigDecimal totalPrice;
    private Long quantity;
    private Instant createdAt;
    private Instant paidAt;
    private Instant updatedAt;

    public Builder() {}

    public Builder id(String id) {
      this.id = id;
      return this;
    }

    public Builder orderedSub(String orderedSub) {
      this.orderedSub = orderedSub;
      return this;
    }

    public Builder orderType(OrderType orderType) {
      this.orderType = orderType == null ? OrderType.PRODUCT : orderType;
      return this;
    }

    public Builder targetId(String targetId) {
      this.targetId = targetId;
      return this;
    }

    public Builder itemName(String itemName) {
      this.itemName = itemName;
      return this;
    }

    public Builder itemCoverImageKey(String itemCoverImageKey) {
      this.itemCoverImageKey = itemCoverImageKey;
      return this;
    }

    public Builder status(OrderStatus status) {
      this.status = status;
      return this;
    }

    public Builder totalPrice(BigDecimal totalPrice) {
      this.totalPrice = totalPrice;
      return this;
    }

    public Builder quantity(Long quantity) {
      this.quantity = quantity;
      return this;
    }

    public Builder createdAt(Instant createdAt) {
      this.createdAt = createdAt;
      return this;
    }

    public Builder paidAt(Instant paidAt) {
      this.paidAt = paidAt;
      return this;
    }

    public Builder updatedAt(Instant updatedAt) {
      this.updatedAt = updatedAt;
      return this;
    }

    public OrderHistorySummaryDdbEntity build() {
      return new OrderHistorySummaryDdbEntity(this);
    }
  }
}