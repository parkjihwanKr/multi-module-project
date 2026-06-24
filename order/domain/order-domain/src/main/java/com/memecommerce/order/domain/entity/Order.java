package com.memecommerce.order.domain.entity;

import java.math.BigDecimal;
import java.time.Instant;

public final class Order {

  private final String id;
  private final OrderType orderType;
  private final String targetId;
  private final BigDecimal price;
  private final BigDecimal totalPrice;
  private final Long quantity;
  private final OrderStatus status;
  private final Instant createdAt;
  private final Instant updatedAt;
  private final Instant paidAt;
  private final Long ver;
  private final String orderedSub;
  private final String itemOwnerSub;
  private final String itemOwnerNickname;
  private final String itemCoverImageKey;
  private final String itemName;
  private final String itemDescription;
  private final String idempotencyKey;
  private final String paymentProvider;
  private final String paymentMethod;
  private final Instant cancelledAt;
  private final OrderTerminationReason cancelReason;
  private final Boolean isDeleted;
  private final String recipientName;
  private final String recipientPhoneNumber;
  private final String recipientAddress;
  private final String shippingMemo;

  private Order(
      String id,
      OrderType orderType,
      String targetId,
      BigDecimal price,
      BigDecimal totalPrice,
      Long quantity,
      OrderStatus status,
      Instant createdAt,
      Instant updatedAt,
      Instant paidAt,
      Long ver,
      String orderedSub,
      String itemOwnerSub,
      String itemOwnerNickname,
      String itemCoverImageKey,
      String itemName,
      String itemDescription,
      String idempotencyKey,
      String paymentProvider,
      String paymentMethod,
      Instant cancelledAt,
      OrderTerminationReason cancelReason,
      Boolean isDeleted,
      String recipientName,
      String recipientPhoneNumber,
      String recipientAddress,
      String shippingMemo
  ) {
    this.id = id;
    this.orderType = orderType == null ? OrderType.PRODUCT : orderType;
    this.targetId = targetId;
    this.price = price;
    this.totalPrice = totalPrice;
    this.quantity = quantity;
    this.status = status;
    this.createdAt = createdAt;
    this.updatedAt = updatedAt;
    this.paidAt = paidAt;
    this.ver = ver;
    this.orderedSub = orderedSub;
    this.itemOwnerSub = itemOwnerSub;
    this.itemOwnerNickname = itemOwnerNickname;
    this.itemCoverImageKey = itemCoverImageKey;
    this.itemName = itemName;
    this.itemDescription = itemDescription;
    this.idempotencyKey = idempotencyKey;
    this.paymentProvider = paymentProvider;
    this.paymentMethod = paymentMethod;
    this.cancelledAt = cancelledAt;
    this.cancelReason = cancelReason;
    this.isDeleted = isDeleted;
    this.recipientName = recipientName;
    this.recipientPhoneNumber = recipientPhoneNumber;
    this.recipientAddress = recipientAddress;
    this.shippingMemo = shippingMemo;
  }

  public String getId() { return id; }
  public OrderType getOrderType() { return orderType == null ? OrderType.PRODUCT : orderType; }
  public String getTargetId() { return targetId; }
  public BigDecimal getPrice() { return price; }
  public BigDecimal getTotalPrice() { return totalPrice; }
  public Long getQuantity() { return quantity; }
  public OrderStatus getStatus() { return status; }
  public Instant getCreatedAt() { return createdAt; }
  public Instant getUpdatedAt() { return updatedAt; }
  public Instant getPaidAt() { return paidAt; }
  public Long getVer() { return ver; }
  public String getOrderedSub() { return orderedSub; }
  public String getItemOwnerSub() { return itemOwnerSub; }
  public String getItemOwnerNickname() { return itemOwnerNickname; }
  public String getItemCoverImageKey() { return itemCoverImageKey; }
  public String getItemName() { return itemName; }
  public String getItemDescription() { return itemDescription; }
  public String getIdempotencyKey() { return idempotencyKey; }
  public String getPaymentProvider() { return paymentProvider; }
  public String getPaymentMethod() { return paymentMethod; }
  public Instant getCancelledAt() { return cancelledAt; }
  public OrderTerminationReason getCancelReason() { return cancelReason; }
  public Boolean getIsDeleted() { return isDeleted; }
  public String getRecipientName() { return recipientName; }
  public String getRecipientPhoneNumber() { return recipientPhoneNumber; }
  public String getRecipientAddress() { return recipientAddress; }
  public String getShippingMemo() { return shippingMemo; }

  public static Builder builder() {
    return new Builder();
  }

  public Builder toBuilder() {
    return builder()
        .id(id)
        .orderType(getOrderType())
        .targetId(targetId)
        .price(price)
        .totalPrice(totalPrice)
        .quantity(quantity)
        .status(status)
        .createdAt(createdAt)
        .updatedAt(updatedAt)
        .paidAt(paidAt)
        .ver(ver)
        .orderedSub(orderedSub)
        .itemOwnerSub(itemOwnerSub)
        .idempotencyKey(idempotencyKey)
        .paymentProvider(paymentProvider)
        .paymentMethod(paymentMethod)
        .cancelledAt(cancelledAt)
        .cancelReason(cancelReason)
        .isDeleted(isDeleted)
        .recipientName(recipientName)
        .recipientPhoneNumber(recipientPhoneNumber)
        .recipientAddress(recipientAddress)
        .shippingMemo(shippingMemo)
        .itemOwnerNickname(itemOwnerNickname)
        .itemCoverImageKey(itemCoverImageKey)
        .itemName(itemName)
        .itemDescription(itemDescription);
  }

  public static final class Builder {

    private String id;
    private OrderType orderType = OrderType.PRODUCT;
    private String targetId;
    private BigDecimal price;
    private BigDecimal totalPrice;
    private Long quantity;
    private OrderStatus status;
    private Instant createdAt;
    private Instant updatedAt;
    private Instant paidAt;
    private Long ver;
    private String orderedSub;
    private String itemOwnerSub;
    private String itemOwnerNickname;
    private String itemCoverImageKey;
    private String itemName;
    private String itemDescription;
    private String idempotencyKey;
    private String paymentKey;
    private String paymentProvider;
    private String paymentMethod;
    private Instant cancelledAt;
    private OrderTerminationReason cancelReason;
    private Boolean isDeleted;
    private String recipientName;
    private String recipientPhoneNumber;
    private String recipientAddress;
    private String shippingMemo;

    public Builder() {
    }

    public Builder id(String v) { this.id = v; return this; }

    public Builder orderType(OrderType v) {
      this.orderType = v == null ? OrderType.PRODUCT : v;
      return this;
    }

    public Builder targetId(String v) { this.targetId = v; return this; }

    @Deprecated
    public Builder productId(String v) { this.targetId = v; return this; }

    public Builder price(BigDecimal v) { this.price = v; return this; }
    public Builder totalPrice(BigDecimal v) { this.totalPrice = v; return this; }
    public Builder quantity(Long v) { this.quantity = v; return this; }
    public Builder status(OrderStatus v) { this.status = v; return this; }
    public Builder createdAt(Instant v) { this.createdAt = v; return this; }
    public Builder updatedAt(Instant v) { this.updatedAt = v; return this; }
    public Builder paidAt(Instant v) { this.paidAt = v; return this; }
    public Builder ver(Long v) { this.ver = v; return this; }
    public Builder orderedSub(String v) { this.orderedSub = v; return this; }
    public Builder itemOwnerSub(String v) { this.itemOwnerSub = v; return this; }
    public Builder itemOwnerNickname(String v) { this.itemOwnerNickname = v; return this; }
    public Builder itemCoverImageKey(String v) { this.itemCoverImageKey = v; return this; }
    public Builder itemName(String v) { this.itemName = v; return this; }
    public Builder itemDescription(String v) { this.itemDescription = v; return this; }
    public Builder idempotencyKey(String v) { this.idempotencyKey = v; return this; }

    /**
     * 기존 호출부 호환을 위해 유지한다.
     * 현재 Order aggregate의 저장 필드에는 포함하지 않는다.
     */
    public Builder paymentKey(String v) {
      this.paymentKey = v;
      return this;
    }

    public Builder paymentProvider(String v) { this.paymentProvider = v; return this; }
    public Builder paymentMethod(String v) { this.paymentMethod = v; return this; }
    public Builder cancelledAt(Instant v) { this.cancelledAt = v; return this; }
    public Builder cancelReason(OrderTerminationReason v) { this.cancelReason = v; return this; }
    public Builder isDeleted(Boolean v) { this.isDeleted = v; return this; }
    public Builder recipientName(String v) { this.recipientName = v; return this; }
    public Builder recipientPhoneNumber(String v) { this.recipientPhoneNumber = v; return this; }
    public Builder recipientAddress(String v) { this.recipientAddress = v; return this; }
    public Builder shippingMemo(String v) { this.shippingMemo = v; return this; }

    public Order build() {
      return new Order(
          id,
          orderType,
          targetId,
          price,
          totalPrice,
          quantity,
          status,
          createdAt,
          updatedAt,
          paidAt,
          ver,
          orderedSub,
          itemOwnerSub,
          itemOwnerNickname,
          itemCoverImageKey,
          itemName,
          itemDescription,
          idempotencyKey,
          paymentProvider,
          paymentMethod,
          cancelledAt,
          cancelReason,
          isDeleted,
          recipientName,
          recipientPhoneNumber,
          recipientAddress,
          shippingMemo
      );
    }
  }
}