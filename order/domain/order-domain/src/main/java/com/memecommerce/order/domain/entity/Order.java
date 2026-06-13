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
  private final String id;                    // 테이블 PK (HASH)
  private final OrderType orderType;
  private final String targetId;
  private final BigDecimal price;             // GSI: StatusPriceIndex의 SK
  private final BigDecimal totalPrice;
  private final Long quantity;
  
  private final OrderStatus status;           // PAYMENT_PENDING, ORDER_REJECTED, ORDER_SUCCEED
  private final Instant createdAt;            // 여러 GSI의 SK (NameIndex, StatusCreatedAtIndex)
  private final Instant updatedAt;            // GSI: UpdatedAtIndex의 SK
  private final Instant paidAt;
  private final Long ver;
  private final String orderedSub;            // 주문한 사람의 닉네임

  // product snapshot info
  private final String productOwnerSub;       // 상품 소유자 닉네임
  private final String productOwnerNickname;
  private final String productCoverImageKey;
  private final String productName;
  private final String productDescription;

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

  @DynamoDbAttribute("productId")
  @DynamoDbSecondaryPartitionKey(indexNames = { "productIdPaidAtIndex" })
  @DynamoDbSecondarySortKey(
      indexNames = {
          "orderedSubProductIdIndex" })
  public String getTargetId() { return targetId; }

  @Deprecated
  public String getProductId() { return targetId; }

  @DynamoDbAttribute("createdAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  @DynamoDbSecondarySortKey(
      indexNames = {"orderedSubCreatedAtIndex"})
  public Instant getCreatedAt() { return createdAt; }

  @DynamoDbAttribute("paidAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  @DynamoDbSecondarySortKey(indexNames = { "productIdPaidAtIndex" })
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
      indexNames = {"orderedSubProductIdIndex", "orderedSubCreatedAtIndex" })
  public String getOrderedSub(){
    return orderedSub;
  }

  @DynamoDbAttribute("productOwnerSub")
  @DynamoDbSecondaryPartitionKey(indexNames = { "productOwnerSubIndex" })
  public String getProductOwnerSub(){
    return productOwnerSub;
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
  @DynamoDbAttribute("productOwnerNickname")
  public String getProductOwnerNickname(){
    return productOwnerNickname;
  }
  @DynamoDbAttribute("productCoverImageKey")
  public String getProductCoverImageKey(){
    return productCoverImageKey;
  }
  @DynamoDbAttribute("productName")
  public String getProductName(){
    return productName;
  }
  @DynamoDbAttribute("productDescription")
  public String getProductDescription(){
    return productDescription;
  }
  public static final class Builder {
    private String id;            // 테이블 PK (HASH)
    private OrderType orderType = OrderType.PRODUCT;
    private String targetId;
    private BigDecimal price;           // GSI: StatusPriceIndex의 SK
    private BigDecimal totalPrice;
    private Long quantity;
    private OrderStatus status;        // 여러 GSI의 PK (Status* 계열, UpdatedAtIndex 등)
    private Instant createdAt;    // 여러 GSI의 SK (NameIndex, StatusCreatedAtIndex)
    private Instant updatedAt;    // GSI: UpdatedAtIndex의 SK
    private Long ver;
    private String orderedSub;       // 주문한 사람의 닉네임
    private String productOwnerSub;  // 상품 소유자 닉네임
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
    private String productOwnerNickname;
    private String productCoverImageKey;
    private String productName;
    private String productDescription;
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
    public Builder productOwnerSub(String v) { this.productOwnerSub = v; return this;}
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
    public Builder productOwnerNickname(String v) { this.productOwnerNickname = v; return this; }
    public Builder productCoverImageKey(String v) { this.productCoverImageKey = v; return this; }
    public Builder productName(String v) { this.productName = v; return this; }
    public Builder productDescription(String v) { this.productDescription = v; return this; }
    public static Builder builder() {
      return new Builder();
    }

    public Order build() {
      return new Order(
          id, orderType, targetId, price, totalPrice, quantity,
          status, createdAt, updatedAt, paidAt, ver,
          orderedSub, productOwnerSub, productOwnerNickname,
          idempotencyKey, paymentProvider, paymentMethod, productCoverImageKey,
          productName, productDescription,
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
        .productOwnerSub(productOwnerSub)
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
        .productOwnerNickname(productOwnerNickname)
        .productCoverImageKey(productCoverImageKey)
        .productName(productName)
        .productDescription(productDescription);
  }
}
