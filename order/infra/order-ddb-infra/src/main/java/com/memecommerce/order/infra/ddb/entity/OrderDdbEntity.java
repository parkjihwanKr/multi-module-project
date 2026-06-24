package com.memecommerce.order.infra.ddb.entity;

import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.entity.OrderTerminationReason;
import com.memecommerce.order.domain.entity.OrderType;
import com.memecommerce.order.infra.ddb.converter.OrderCancelReasonConverter;
import com.memecommerce.order.infra.ddb.converter.OrderStatusConverter;
import com.memecommerce.order.infra.ddb.converter.OrderTypeConverter;
import com.memecommerce.platform.aws.ddb.converter.InstantEpochMillisConverter;
import java.math.BigDecimal;
import java.time.Instant;
import software.amazon.awssdk.enhanced.dynamodb.extensions.annotations.DynamoDbVersionAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbConvertedBy;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbImmutable;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSecondaryPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSecondarySortKey;

@DynamoDbImmutable(builder = OrderDdbEntity.Builder.class)
public final class OrderDdbEntity {

  public static final String TARGET_ID_PAID_AT_INDEX = "targetIdPaidAtIndex";
  public static final String ORDERED_SUB_TARGET_ID_INDEX = "orderedSubTargetIdIndex";
  public static final String ORDERED_SUB_CREATED_AT_INDEX = "orderedSubCreatedAtIndex";
  public static final String ITEM_OWNER_SUB_INDEX = "itemOwnerSubIndex";
  public static final String IDEMPOTENCY_KEY_INDEX = "idempotencyKeyIndex";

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

  private OrderDdbEntity(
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

  public static OrderDdbEntity from(Order domain) {
    return builder()
        .id(domain.getId())
        .orderType(domain.getOrderType())
        .targetId(domain.getTargetId())
        .price(domain.getPrice())
        .totalPrice(domain.getTotalPrice())
        .quantity(domain.getQuantity())
        .status(domain.getStatus())
        .createdAt(domain.getCreatedAt())
        .updatedAt(domain.getUpdatedAt())
        .paidAt(domain.getPaidAt())
        .ver(domain.getVer())
        .orderedSub(domain.getOrderedSub())
        .itemOwnerSub(domain.getItemOwnerSub())
        .itemOwnerNickname(domain.getItemOwnerNickname())
        .itemCoverImageKey(domain.getItemCoverImageKey())
        .itemName(domain.getItemName())
        .itemDescription(domain.getItemDescription())
        .idempotencyKey(domain.getIdempotencyKey())
        .paymentProvider(domain.getPaymentProvider())
        .paymentMethod(domain.getPaymentMethod())
        .cancelledAt(domain.getCancelledAt())
        .cancelReason(domain.getCancelReason())
        .isDeleted(domain.getIsDeleted())
        .recipientName(domain.getRecipientName())
        .recipientPhoneNumber(domain.getRecipientPhoneNumber())
        .recipientAddress(domain.getRecipientAddress())
        .shippingMemo(domain.getShippingMemo())
        .build();
  }

  public Order toDomain() {
    return Order.builder()
        .id(id)
        .orderType(orderType)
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
        .itemOwnerNickname(itemOwnerNickname)
        .itemCoverImageKey(itemCoverImageKey)
        .itemName(itemName)
        .itemDescription(itemDescription)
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
        .build();
  }

  @DynamoDbPartitionKey
  @DynamoDbAttribute("id")
  public String getId() { return id; }

  @DynamoDbAttribute("orderType")
  @DynamoDbConvertedBy(OrderTypeConverter.class)
  public OrderType getOrderType() { return orderType == null ? OrderType.PRODUCT : orderType; }

  @DynamoDbSecondaryPartitionKey(indexNames = TARGET_ID_PAID_AT_INDEX)
  @DynamoDbSecondarySortKey(indexNames = ORDERED_SUB_TARGET_ID_INDEX)
  @DynamoDbAttribute("targetId")
  public String getTargetId() { return targetId; }

  @DynamoDbAttribute("price")
  public BigDecimal getPrice() { return price; }

  @DynamoDbAttribute("totalPrice")
  public BigDecimal getTotalPrice() { return totalPrice; }

  @DynamoDbAttribute("quantity")
  public Long getQuantity() { return quantity; }

  @DynamoDbAttribute("status")
  @DynamoDbConvertedBy(OrderStatusConverter.class)
  public OrderStatus getStatus() { return status; }

  @DynamoDbSecondarySortKey(indexNames = ORDERED_SUB_CREATED_AT_INDEX)
  @DynamoDbAttribute("createdAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  public Instant getCreatedAt() { return createdAt; }

  @DynamoDbAttribute("updatedAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  public Instant getUpdatedAt() { return updatedAt; }

  @DynamoDbSecondarySortKey(indexNames = TARGET_ID_PAID_AT_INDEX)
  @DynamoDbAttribute("paidAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  public Instant getPaidAt() { return paidAt; }

  @DynamoDbVersionAttribute
  public Long getVer() { return ver; }

  @DynamoDbSecondaryPartitionKey(indexNames = {
      ORDERED_SUB_TARGET_ID_INDEX,
      ORDERED_SUB_CREATED_AT_INDEX
  })
  @DynamoDbAttribute("orderedSub")
  public String getOrderedSub() { return orderedSub; }

  @DynamoDbSecondaryPartitionKey(indexNames = ITEM_OWNER_SUB_INDEX)
  @DynamoDbAttribute("itemOwnerSub")
  public String getItemOwnerSub() { return itemOwnerSub; }

  @DynamoDbAttribute("itemOwnerNickname")
  public String getItemOwnerNickname() { return itemOwnerNickname; }

  @DynamoDbAttribute("itemCoverImageKey")
  public String getItemCoverImageKey() { return itemCoverImageKey; }

  @DynamoDbAttribute("itemName")
  public String getItemName() { return itemName; }

  @DynamoDbAttribute("itemDescription")
  public String getItemDescription() { return itemDescription; }

  @DynamoDbSecondaryPartitionKey(indexNames = IDEMPOTENCY_KEY_INDEX)
  @DynamoDbAttribute("idempotencyKey")
  public String getIdempotencyKey() { return idempotencyKey; }

  @DynamoDbAttribute("paymentProvider")
  public String getPaymentProvider() { return paymentProvider; }

  @DynamoDbAttribute("paymentMethod")
  public String getPaymentMethod() { return paymentMethod; }

  @DynamoDbAttribute("cancelledAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  public Instant getCancelledAt() { return cancelledAt; }

  @DynamoDbAttribute("cancelReason")
  @DynamoDbConvertedBy(OrderCancelReasonConverter.class)
  public OrderTerminationReason getCancelReason() { return cancelReason; }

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

  public static Builder builder() {
    return new Builder();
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
    private String paymentProvider;
    private String paymentMethod;
    private Instant cancelledAt;
    private OrderTerminationReason cancelReason;
    private Boolean isDeleted;
    private String recipientName;
    private String recipientPhoneNumber;
    private String recipientAddress;
    private String shippingMemo;

    public Builder() {}

    public Builder id(String v) { this.id = v; return this; }
    public Builder orderType(OrderType v) { this.orderType = v == null ? OrderType.PRODUCT : v; return this; }
    public Builder targetId(String v) { this.targetId = v; return this; }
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
    public Builder paymentProvider(String v) { this.paymentProvider = v; return this; }
    public Builder paymentMethod(String v) { this.paymentMethod = v; return this; }
    public Builder cancelledAt(Instant v) { this.cancelledAt = v; return this; }
    public Builder cancelReason(OrderTerminationReason v) { this.cancelReason = v; return this; }
    public Builder isDeleted(Boolean v) { this.isDeleted = v; return this; }
    public Builder recipientName(String v) { this.recipientName = v; return this; }
    public Builder recipientPhoneNumber(String v) { this.recipientPhoneNumber = v; return this; }
    public Builder recipientAddress(String v) { this.recipientAddress = v; return this; }
    public Builder shippingMemo(String v) { this.shippingMemo = v; return this; }

    public OrderDdbEntity build() {
      return new OrderDdbEntity(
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