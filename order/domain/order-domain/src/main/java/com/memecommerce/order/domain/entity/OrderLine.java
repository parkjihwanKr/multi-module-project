package com.memecommerce.order.domain.entity;

import com.memecommerce.common.types.ProductInventoryKey;
import java.math.BigDecimal;
import java.util.Objects;

/** 결제 및 후속 처리에 필요한 주문 항목 스냅샷이다. */
public final class OrderLine {
  private final OrderType targetType;
  private final String targetId;
  private final String targetItemColor;
  private final String targetItemSize;
  private final long quantity;
  private final BigDecimal unitPrice;
  private final BigDecimal totalPrice;
  private final String cartItemId;
  private final String reservationId;
  private final String sellerId;

  private OrderLine(Builder builder) {
    this.targetType = Objects.requireNonNull(builder.targetType, "targetType");
    this.targetId = Objects.requireNonNull(builder.targetId, "targetId");
    if (targetId.isBlank()) throw new IllegalArgumentException("주문 대상 ID는 필수입니다.");
    if (builder.quantity <= 0) throw new IllegalArgumentException("quantity must be positive");
    this.quantity = builder.quantity;
    this.unitPrice = Objects.requireNonNull(builder.unitPrice, "unitPrice");
    this.totalPrice = Objects.requireNonNull(builder.totalPrice, "totalPrice");
    if (unitPrice.signum() < 0
        || totalPrice.compareTo(unitPrice.multiply(BigDecimal.valueOf(quantity))) != 0)
      throw new IllegalArgumentException("주문 항목 금액이 일치하지 않습니다.");
    this.targetItemColor = ProductInventoryKey.option(builder.targetItemColor);
    this.targetItemSize = ProductInventoryKey.sizeOption(builder.targetItemSize);
    ProductInventoryKey.of(targetId, targetItemColor, targetItemSize);
    if (targetType != OrderType.PRODUCT && (targetItemColor != null || targetItemSize != null))
      throw new IllegalArgumentException("색상·사이즈는 실물 상품에만 지정할 수 있습니다.");
    this.cartItemId = builder.cartItemId;
    this.reservationId = builder.reservationId;
    this.sellerId = builder.sellerId;
  }

  public static Builder builder() {
    return new Builder();
  }

  public OrderType getTargetType() {
    return targetType;
  }

  public String getTargetId() {
    return targetId;
  }

  public String getTargetItemColor() {
    return targetItemColor;
  }

  public String getTargetItemSize() {
    return targetItemSize;
  }

  public String getInventoryId() {
    return ProductInventoryKey.of(targetId, targetItemColor, targetItemSize);
  }

  public long getQuantity() {
    return quantity;
  }

  public BigDecimal getUnitPrice() {
    return unitPrice;
  }

  public BigDecimal getTotalPrice() {
    return totalPrice;
  }

  public String getCartItemId() {
    return cartItemId;
  }

  public String getSellerId() {
    return sellerId;
  }

  public String getReservationId() {
    return reservationId;
  }

  public static final class Builder {
    private OrderType targetType;
    private String targetId;
    private String targetItemColor;
    private String targetItemSize;
    private long quantity;
    private BigDecimal unitPrice;
    private BigDecimal totalPrice;
    private String cartItemId;
    private String reservationId;
    private String sellerId;

    public Builder targetType(OrderType value) {
      this.targetType = value;
      return this;
    }

    public Builder targetId(String value) {
      this.targetId = value;
      return this;
    }

    public Builder targetItemColor(String value) {
      this.targetItemColor = value;
      return this;
    }

    public Builder targetItemSize(String value) {
      this.targetItemSize = value;
      return this;
    }

    public Builder quantity(long value) {
      this.quantity = value;
      return this;
    }

    public Builder unitPrice(BigDecimal value) {
      this.unitPrice = value;
      return this;
    }

    public Builder totalPrice(BigDecimal value) {
      this.totalPrice = value;
      return this;
    }

    public Builder cartItemId(String value) {
      this.cartItemId = value;
      return this;
    }

    public Builder reservationId(String value) {
      this.reservationId = value;
      return this;
    }

    public Builder sellerId(String value) {
      this.sellerId = value;
      return this;
    }

    public OrderLine build() {
      return new OrderLine(this);
    }
  }
}
