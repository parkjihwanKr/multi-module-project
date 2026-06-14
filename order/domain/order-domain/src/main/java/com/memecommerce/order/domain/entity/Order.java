package com.memecommerce.order.domain.entity;

import com.memecommerce.common.entity.InstantEpochMillisConverter;
import java.math.BigDecimal;
import java.time.Instant;
import lombok.AllArgsConstructor;
import software.amazon.awssdk.enhanced.dynamodb.extensions.annotations.DynamoDbVersionAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbConvertedBy;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbImmutable;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSecondaryPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSecondarySortKey;

@AllArgsConstructor
@DynamoDbImmutable(builder = Order.Builder.class)
public final class Order {
  private final String id;                    // ?뚯씠釉?PK (HASH)
  private final OrderType orderType;
  private final String targetId;
  private final BigDecimal price;             // GSI: StatusPriceIndex??SK
  private final BigDecimal totalPrice;
  private final Long quantity;
  
  private final OrderStatus status;           // PAYMENT_PENDING, ORDER_REJECTED, ORDER_SUCCEED
  private final Instant createdAt;            // ?щ윭 GSI??SK (NameIndex, StatusCreatedAtIndex)
  private final Instant updatedAt;            // GSI: UpdatedAtIndex??SK
  private final Instant paidAt;
  private final Long ver;
  private final String orderedSub;            // 二쇰Ц???щ엺???됰꽕??

  // product snapshot info
  private final String itemOwnerSub;       // ?곹뭹 ?뚯쑀???됰꽕??
  private final String itemOwnerNickname;
  private final String itemCoverImageKey;
  private final String itemName;
  private final String itemDescription;

  private final String idempotencyKey;        // GSI 1 partitionKey
  private final String paymentProvider;
  private final String paymentMethod;

  private final Instant cancelledAt;
  private final OrderTerminationReason cancelReason;
  private final Boolean isDeleted;            // soft delete flag

  private final String recipientName;
  private final String recipientPhoneNumber;
  private final String recipientAddress;
  private final String shippingMemo;


  @DynamoDbPartitionKey
  @DynamoDbAttribute("id")
  public String getId() { return id; }

  @DynamoDbAttribute("orderType")
  @DynamoDbConvertedBy(OrderTypeConverter.class)
  public OrderType getOrderType() {
    return orderType == null ? OrderType.PRODUCT : orderType;
  }

  @DynamoDbAttribute("targetId")
  @DynamoDbSecondaryPartitionKey(indexNames = { "targetIdPaidAtIndex" })
  @DynamoDbSecondarySortKey(
      indexNames = {
          "orderedSubTargetIdIndex" })
  public String getTargetId() { return targetId; }

  @DynamoDbAttribute("createdAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  @DynamoDbSecondarySortKey(
      indexNames = {"orderedSubCreatedAtIndex"})
  public Instant getCreatedAt() { return createdAt; }

  @DynamoDbAttribute("paidAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  @DynamoDbSecondarySortKey(indexNames = { "targetIdPaidAtIndex" })
  public Instant getPaidAt() { return paidAt; }

  @DynamoDbAttribute("status")
  @DynamoDbConvertedBy(OrderStatusConverter.class)
  public OrderStatus getStatus() { return status; }

  @DynamoDbAttribute("price")
  public BigDecimal getPrice() { return price; }

  @DynamoDbAttribute("totalPrice")
  public BigDecimal getTotalPrice() { return totalPrice; }

  @DynamoDbAttribute("updatedAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  public Instant getUpdatedAt() { return updatedAt; }

  @DynamoDbAttribute("quantity")
  public Long getQuantity() { return quantity; }

  @DynamoDbVersionAttribute
  public Long getVer(){ return this.ver; }

  @DynamoDbAttribute("orderedSub")
  @DynamoDbSecondaryPartitionKey(
      indexNames = {"orderedSubTargetIdIndex", "orderedSubCreatedAtIndex" })
  public String getOrderedSub(){
    return orderedSub;
  }

  @DynamoDbAttribute("itemOwnerSub")
  @DynamoDbSecondaryPartitionKey(indexNames = { "itemOwnerSubIndex" })
  public String getItemOwnerSub(){
    return itemOwnerSub;
  }

  @DynamoDbAttribute("idempotencyKey")
  @DynamoDbSecondaryPartitionKey(
      indexNames = { "idempotencyKeyIndex" })
  public String getIdempotencyKey() { return idempotencyKey; }
  @DynamoDbAttribute("paymentProvider")
  public String getPaymentProvider() { return paymentProvider; }
  @DynamoDbAttribute("paymentMethod")
  public String getPaymentMethod() { return paymentMethod; }

  @DynamoDbAttribute("cancelledAt")
  public Instant getCancelledAt(){
    return cancelledAt;
  }
  @DynamoDbAttribute("cancelReason")
  @DynamoDbConvertedBy(OrderCancelReasonConverter.class)
  public OrderTerminationReason getCancelReason(){
    return cancelReason;
  }
  @DynamoDbAttribute("isDeleted")
  public Boolean getIsDeleted() { return isDeleted; }
  @DynamoDbAttribute("recipientName")
  public String getRecipientName() { return recipientName; }
  @DynamoDbAttribute("recipientPhoneNumber")
  public String getRecipientPhoneNumber() { return recipientPhoneNumber; }
  @DynamoDbAttribute("recipientAddress")
  public String getRecipientAddress() { return recipientAddress; }
  @DynamoDbAttribute("shippingMemo")
  public String getShippingMemo() { return shippingMemo; }
  @DynamoDbAttribute("itemOwnerNickname")
  public String getItemOwnerNickname(){
    return itemOwnerNickname;
  }
  @DynamoDbAttribute("itemCoverImageKey")
  public String getItemCoverImageKey(){
    return itemCoverImageKey;
  }
  @DynamoDbAttribute("itemName")
  public String getItemName(){
    return itemName;
  }
  @DynamoDbAttribute("itemDescription")
  public String getItemDescription(){
    return itemDescription;
  }
  public static final class Builder {
    private String id;            // ?뚯씠釉?PK (HASH)
    private OrderType orderType = OrderType.PRODUCT;
    private String targetId;
    private BigDecimal price;           // GSI: StatusPriceIndex??SK
    private BigDecimal totalPrice;
    private Long quantity;
    private OrderStatus status;        // ?щ윭 GSI??PK (Status* 怨꾩뿴, UpdatedAtIndex ??
    private Instant createdAt;    // ?щ윭 GSI??SK (NameIndex, StatusCreatedAtIndex)
    private Instant updatedAt;    // GSI: UpdatedAtIndex??SK
    private Long ver;
    private String orderedSub;       // 二쇰Ц???щ엺???됰꽕??
    private String itemOwnerSub;  // ?곹뭹 ?뚯쑀???됰꽕??
    private Instant paidAt;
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
    private String itemOwnerNickname;
    private String itemCoverImageKey;
    private String itemName;
    private String itemDescription;
    public Builder() {}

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
    public Builder ver(Long v) { this.ver = v; return this;}
    public Builder orderedSub(String v) { this.orderedSub = v; return this;}
    public Builder itemOwnerSub(String v) { this.itemOwnerSub = v; return this;}
    public Builder idempotencyKey(String v) {this.idempotencyKey = v; return this;}
    public Builder paymentKey(String v) {this.paymentKey = v; return this;}
    public Builder paymentProvider(String v) {this.paymentProvider = v; return this;}
    public Builder paymentMethod(String v) {this.paymentMethod = v; return this;}
    public Builder cancelledAt(Instant v) {this.cancelledAt = v; return this;}
    public Builder cancelReason(OrderTerminationReason v) {this.cancelReason = v; return this;}
    public Builder isDeleted(Boolean v) {this.isDeleted = v; return this;}
    public Builder recipientName(String v) { this.recipientName = v; return this; }
    public Builder recipientPhoneNumber(String v) { this.recipientPhoneNumber = v; return this; }
    public Builder recipientAddress(String v) { this.recipientAddress = v; return this; }
    public Builder shippingMemo(String v) { this.shippingMemo = v; return this; }
    public Builder itemOwnerNickname(String v) { this.itemOwnerNickname = v; return this; }
    public Builder itemCoverImageKey(String v) { this.itemCoverImageKey = v; return this; }
    public Builder itemName(String v) { this.itemName = v; return this; }
    public Builder itemDescription(String v) { this.itemDescription = v; return this; }
    public static Builder builder() {
      return new Builder();
    }

    public Order build() {
      return new Order(
          id, orderType, targetId, price, totalPrice, quantity,
          status, createdAt, updatedAt, paidAt, ver,
          orderedSub, itemOwnerSub, itemOwnerNickname,
          idempotencyKey, paymentProvider, paymentMethod, itemCoverImageKey,
          itemName, itemDescription,
          cancelledAt, cancelReason, isDeleted, recipientName,
          recipientPhoneNumber, recipientAddress, shippingMemo
      );
    }
  }

  public Builder toBuilder() {
    return Builder.builder()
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
}
