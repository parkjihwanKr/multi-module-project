package com.memecommerce.order.domain.entity;

import java.math.BigDecimal;
import java.time.Instant;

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

  private OrderHistorySummary(Builder builder) {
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

  public static OrderHistorySummary from(Order order) {
    return builder()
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

  public String getId() {
    return id;
  }

  public String getOrderedSub() {
    return orderedSub;
  }

  public OrderType getOrderType() {
    return orderType;
  }

  public String getTargetId() {
    return targetId;
  }

  public String getItemName() {
    return itemName;
  }

  public String getItemCoverImageKey() {
    return itemCoverImageKey;
  }

  public OrderStatus getStatus() {
    return status;
  }

  public BigDecimal getTotalPrice() {
    return totalPrice;
  }

  public Long getQuantity() {
    return quantity;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }

  public Instant getPaidAt() {
    return paidAt;
  }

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

    private Builder() {}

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

    public OrderHistorySummary build() {
      return new OrderHistorySummary(this);
    }
  }
}
