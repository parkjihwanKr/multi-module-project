package com.memecommerce.payment.domain.entity;

import com.memecommerce.common.entity.InstantEpochMillisConverter;
import java.math.BigDecimal;
import java.time.Instant;
import software.amazon.awssdk.enhanced.dynamodb.extensions.annotations.DynamoDbVersionAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbConvertedBy;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbImmutable;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbPartitionKey;

/**
 * 결제 엔티티 (Immutable)
 * - PK: id
 * - status 는 문자열로 저장/조회 (PaymentStatusConverter)
 * - 시간 필드는 epoch millis 로 저장/조회 (InstantEpochMillisConverter)
 */
@DynamoDbImmutable(builder = Payment.Builder.class)
public final class Payment {

  private final String id;                // HASH key
  private final PaymentStatus status;     // 결제 상태 (e.g., PENDING, SUCCEEDED, FAILED, CANCELED, REFUNDED)
  private final Instant createdAt;
  private final Instant updatedAt;
  private final Long ver;                 // Optimistic Lock (@DynamoDbVersionAttribute)

  private final String orderId;
  private final String productId;
  private final BigDecimal productPrice;  // 단가 스냅샷
  private final Long productQuantity;     // 수량 스냅샷
  private final BigDecimal totalPrice;    // 합계 = price * qty
  private final String currency;          // ISO-4217 (e.g., "KRW")

  private final PaymentProvider provider; // e.g., "stripe", "toss"
  private final String paymentIntentId;   // PG 고유 키(멱등/중복 처리에 사용)
  private final String receiptUrl;        // 영수증 링크 (선택)
  private final String paymentKeyId;
  private final String providerStatus;    // TossPayment Status : DONE, CANCELED
  private final Instant approvedAt;       // TossPayment approvedAt
  @DynamoDbPartitionKey
  @DynamoDbAttribute("id")
  public String getId() { return id; }

  @DynamoDbAttribute("status")
  @DynamoDbConvertedBy(PaymentStatusConverter.class)
  public PaymentStatus getStatus() { return status; }

  @DynamoDbAttribute("createdAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  public Instant getCreatedAt() { return createdAt; }

  @DynamoDbAttribute("updatedAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  public Instant getUpdatedAt() { return updatedAt; }

  @DynamoDbVersionAttribute
  public Long getVer() { return ver; }

  @DynamoDbAttribute("orderId")
  public String getOrderId() { return orderId; }

  @DynamoDbAttribute("productId")
  public String getProductId() { return productId; }

  @DynamoDbAttribute("productPrice")
  public BigDecimal getProductPrice() { return productPrice; }

  @DynamoDbAttribute("productQuantity")
  public Long getProductQuantity() { return productQuantity; }

  @DynamoDbAttribute("totalPrice")
  public BigDecimal getTotalPrice() { return totalPrice; }

  @DynamoDbAttribute("currency")
  public String getCurrency() { return currency; }

  @DynamoDbAttribute("provider")
  @DynamoDbConvertedBy(PaymentProviderConverter.class)
  public PaymentProvider getProvider() { return provider; }

  @DynamoDbAttribute("paymentIntentId")
  public String getPaymentIntentId() { return paymentIntentId; }

  @DynamoDbAttribute("receiptUrl")
  public String getReceiptUrl() { return receiptUrl; }

  @DynamoDbAttribute("paymentKeyId")
  public String getPaymentKeyId() { return paymentKeyId; }

  @DynamoDbAttribute("receiptUrl")
  public String getProviderStatus() { return providerStatus; }

  @DynamoDbAttribute("approvedAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  public Instant getApprovedAt() { return approvedAt; }

  public Payment(
      String id, PaymentStatus status, Instant createdAt, Instant updatedAt,
      Long ver, String orderId, String productId, BigDecimal productPrice,
      Long productQuantity, BigDecimal totalPrice, String currency, PaymentProvider provider,
      String paymentIntentId, String receiptUrl, String paymentKeyId,
      Instant approvedAt, String providerStatus) {
    this.id = id;
    this.status = status;
    this.createdAt = createdAt;
    this.updatedAt = updatedAt;
    this.ver = ver;
    this.orderId = orderId;
    this.productId = productId;
    this.productPrice = productPrice;
    this.productQuantity = productQuantity;
    this.totalPrice = totalPrice;
    this.currency = currency;
    this.provider = provider;
    this.paymentIntentId = paymentIntentId;
    this.receiptUrl = receiptUrl;
    this.paymentKeyId = paymentKeyId;
    this.approvedAt = approvedAt;
    this.providerStatus = providerStatus;
  }

  public static final class Builder {
    private String id;
    private PaymentStatus status;
    private Instant createdAt;
    private Instant updatedAt;
    private Long ver;
    private String orderId;
    private String productId;
    private BigDecimal productPrice;
    private Long productQuantity;
    private BigDecimal totalPrice;
    private String currency;
    private PaymentProvider provider;
    private String paymentIntentId;
    private String receiptUrl;
    private String paymentKeyId;
    private String providerStatus;
    private Instant approvedAt;

    public Builder id(String v) { this.id = v; return this; }
    public Builder status(PaymentStatus v) { this.status = v; return this; }
    public Builder createdAt(Instant v) { this.createdAt = v; return this; }
    public Builder updatedAt(Instant v) { this.updatedAt = v; return this; }
    public Builder ver(Long v) { this.ver = v; return this; }
    public Builder orderId(String v) { this.orderId = v; return this; }
    public Builder productId(String v) { this.productId = v; return this; }
    public Builder productPrice(BigDecimal v) { this.productPrice = v; return this; }
    public Builder productQuantity(Long v) { this.productQuantity = v; return this; }
    public Builder totalPrice(BigDecimal v) { this.totalPrice = v; return this; }
    public Builder currency(String v) { this.currency = v; return this; }
    public Builder provider(PaymentProvider v) { this.provider = v; return this; }
    public Builder paymentIntentId(String v) { this.paymentIntentId = v; return this; }
    public Builder receiptUrl(String v) { this.receiptUrl = v; return this; }
    public Builder paymentKeyId(String v) { this.paymentKeyId = v; return this; }
    public Builder providerStatus(String v) { this.providerStatus = v; return this; }
    public Builder approvedAt(Instant v) { this.approvedAt = v; return this; };
    public static Builder builder() {
      return new Builder();
    }

    public Payment build() {
      return new Payment(
          id, status, createdAt, updatedAt, ver, orderId,
          productId, productPrice, productQuantity, totalPrice,
          currency, provider, paymentIntentId, receiptUrl, paymentKeyId,
          approvedAt, providerStatus);
    }
  }
}
