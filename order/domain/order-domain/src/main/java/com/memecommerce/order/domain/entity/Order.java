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
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

@AllArgsConstructor
@DynamoDbImmutable(builder = Order.Builder.class)
public final class Order {
  private final String id;            // 테이블 PK (HASH)
  private final String productId;     // 상품 ID
  private final BigDecimal price;     // GSI: StatusPriceIndex의 SK
  private final BigDecimal totalPrice;
  private final Long quantity;

  private final OrderStatus status;   // PAYMENT_PENDING, ORDER_REJECTED, ORDER_SUCCEED
  private final Instant createdAt;    // 여러 GSI의 SK (NameIndex, StatusCreatedAtIndex)
  private final Instant updatedAt;    // GSI: UpdatedAtIndex의 SK
  private final Instant paidAt;
  private final Long ver;
  private final String orderedNickname;       // 주문한 사람의 닉네임
  private final String productOwnerNickname;  // 상품 소유자 닉네임
  private final String idempotencyKey;        // GSI 1 partitionKey

  private final String paymentKey;
  private final String paymentProvider;
  private final String paymentMethod;

  private final Instant cancelledAt;
  private final String cancelReason;

  @DynamoDbPartitionKey
  @DynamoDbAttribute("id")
  public String getId() { return id; }

  @DynamoDbAttribute("productId")
  @DynamoDbSecondarySortKey(
      indexNames = {
          "orderedNicknameProductIdIndex" })
  public String getProductId() { return productId; }

  @DynamoDbAttribute("createdAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  @DynamoDbSecondarySortKey(
      indexNames = {"orderedNicknameCreatedAtIndex"})
  public Instant getCreatedAt() { return createdAt; }

  @DynamoDbAttribute("paidAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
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

  @DynamoDbAttribute("orderedNickname")
  @DynamoDbSecondaryPartitionKey(
      indexNames = {
          "orderedNicknameProductIdIndex",
          "orderedNicknameCreatedAtIndex" })
  public String getOrderedNickname(){
    return orderedNickname;
  }

  @DynamoDbAttribute("productOwnerNickname")
  public String getProductOwnerNickname(){
    return productOwnerNickname;
  }

  @DynamoDbAttribute("idempotencyKey")
  @DynamoDbSecondaryPartitionKey(
      indexNames = { "idempotencyKeyIndex" })
  public String getIdempotencyKey() { return idempotencyKey; }

  @DynamoDbAttribute("paymentKey")
  public String getPaymentKey(){
    return paymentKey;
  }
  @DynamoDbAttribute("paymentProvider")
  public String getPaymentProvider(){
    return paymentProvider;
  }
  @DynamoDbAttribute("paymentMethod")
  public String getPaymentMethod(){
    return paymentMethod;
  }
  @DynamoDbAttribute("cancelledAt")
  public Instant getCancelledAt(){
    return cancelledAt;
  }
  @DynamoDbAttribute("cancelReason")
  public String getCancelReason(){
    return cancelReason;
  }
  public static final class Builder {
    private String id;            // 테이블 PK (HASH)
    private String productId;     // 상품 ID
    private BigDecimal price;           // GSI: StatusPriceIndex의 SK
    private BigDecimal totalPrice;
    private Long quantity;
    private OrderStatus status;        // 여러 GSI의 PK (Status* 계열, UpdatedAtIndex 등)
    private Instant createdAt;    // 여러 GSI의 SK (NameIndex, StatusCreatedAtIndex)
    private Instant updatedAt;    // GSI: UpdatedAtIndex의 SK
    private Long ver;
    private String orderedNickname;       // 주문한 사람의 닉네임
    private String productOwnerNickname;  // 상품 소유자 닉네임
    private Instant paidAt;
    private String idempotencyKey;
    private String paymentKey;
    private String paymentProvider;
    private String paymentMethod;
    private Instant cancelledAt;
    private String cancelReason;
    public Builder() {}

    public Builder id(String v) { this.id = v; return this; }
    public Builder productId(String v) { this.productId = v; return this; }

    public Builder price(BigDecimal v) { this.price = v; return this; }
    public Builder totalPrice(BigDecimal v) { this.totalPrice = v; return this; }
    public Builder quantity(Long v) { this.quantity = v; return this; }
    public Builder status(OrderStatus v) { this.status = v; return this; }
    public Builder createdAt(Instant v) { this.createdAt = v; return this; }
    public Builder updatedAt(Instant v) { this.updatedAt = v; return this; }
    public Builder paidAt(Instant v) { this.paidAt = v; return this; }
    public Builder ver(Long v) { this.ver = v; return this;}
    public Builder orderedNickname(String v) { this.orderedNickname = v; return this;}
    public Builder productOwnerNickname(String v) { this.productOwnerNickname = v; return this;}
    public Builder idempotencyKey(String v) {this.idempotencyKey = v; return this;}
    public Builder paymentKey(String v) {this.paymentKey = v; return this;}
    public Builder paymentProvider(String v) {this.paymentProvider = v; return this;}
    public Builder paymentMethod(String v) {this.paymentMethod = v; return this;}
    public Builder cancelledAt(Instant v) {this.cancelledAt = v; return this;}
    public Builder cancelReason(String v) {this.cancelReason = v; return this;}
    public static Builder builder() {
      return new Builder();
    }

    public Order build() {
      return new Order(
          id, productId, price, totalPrice, quantity,
          status, createdAt, updatedAt, paidAt, ver,
          orderedNickname, productOwnerNickname, idempotencyKey,
          paymentKey, paymentProvider, paymentMethod,
          cancelledAt, cancelReason);
    }
  }

}
