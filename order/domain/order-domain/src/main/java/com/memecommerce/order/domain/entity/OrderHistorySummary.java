package com.memecommerce.order.domain.entity;

import com.memecommerce.common.entity.InstantEpochMillisConverter;
import java.math.BigDecimal;
import java.time.Instant;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbConvertedBy;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbImmutable;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSecondaryPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSecondarySortKey;

@DynamoDbImmutable(builder = OrderHistorySummary.Builder.class)
public final class OrderHistorySummary {
  public static final String ID_PREFIX = "ORDER_HISTORY_SUMMARY#";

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

  public OrderHistorySummary(
      String id,
      String orderedSub,
      OrderType orderType,
      String targetId,
      String itemName,
      String itemCoverImageKey,
      OrderStatus status,
      BigDecimal totalPrice,
      Long quantity,
      Instant createdAt,
      Instant paidAt,
      Instant updatedAt) {
    this.id = id;
    this.orderedSub = orderedSub;
    this.orderType = orderType;
    this.targetId = targetId;
    this.itemName = itemName;
    this.itemCoverImageKey = itemCoverImageKey;
    this.status = status;
    this.totalPrice = totalPrice;
    this.quantity = quantity;
    this.createdAt = createdAt;
    this.paidAt = paidAt;
    this.updatedAt = updatedAt;
  }

  public static OrderHistorySummary from(Order order) {
    return Builder.builder()
        .id(order.getId())
        .orderedSub(order.getOrderedSub())
        .orderType(order.getOrderType())
        .targetId(order.getTargetId())
        .itemName(order.getItemName())
        .itemCoverImageKey(order.getItemCoverImageKey())
        .status(order.getStatus())
        .totalPrice(order.getTotalPrice())
        .quantity(order.getQuantity())
        .createdAt(order.getCreatedAt())
        .paidAt(order.getPaidAt())
        .updatedAt(order.getUpdatedAt())
        .build();
  }

  @DynamoDbPartitionKey
  @DynamoDbAttribute("id")
  public String getId() {
    return id;
  }

  @DynamoDbAttribute("orderedSub")
  @DynamoDbSecondaryPartitionKey(indexNames = { "orderedSubCreatedAtIndex" })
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
  @DynamoDbSecondarySortKey(indexNames = { "orderedSubCreatedAtIndex" })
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

    public static Builder builder() {
      return new Builder();
    }

    public Builder id(String v) { this.id = v; return this; }
    public Builder orderedSub(String v) { this.orderedSub = v; return this; }
    public Builder orderType(OrderType v) {
      this.orderType = v == null ? OrderType.PRODUCT : v;
      return this;
    }
    public Builder targetId(String v) { this.targetId = v; return this; }
    public Builder itemName(String v) { this.itemName = v; return this; }
    public Builder itemCoverImageKey(String v) { this.itemCoverImageKey = v; return this; }
    public Builder status(OrderStatus v) { this.status = v; return this; }
    public Builder totalPrice(BigDecimal v) { this.totalPrice = v; return this; }
    public Builder quantity(Long v) { this.quantity = v; return this; }
    public Builder createdAt(Instant v) { this.createdAt = v; return this; }
    public Builder paidAt(Instant v) { this.paidAt = v; return this; }
    public Builder updatedAt(Instant v) { this.updatedAt = v; return this; }

    public OrderHistorySummary build() {
      return new OrderHistorySummary(
          id, orderedSub, orderType, targetId, itemName, itemCoverImageKey, status,
          totalPrice, quantity, createdAt, paidAt, updatedAt);
    }
  }
}
