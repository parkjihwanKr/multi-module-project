package com.memecommerce.payment.domain.entity;

import com.memecommerce.common.entity.InstantEpochMillisConverter;
import java.math.BigDecimal;
import java.time.Instant;
import software.amazon.awssdk.enhanced.dynamodb.extensions.annotations.DynamoDbVersionAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbConvertedBy;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbImmutable;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbPartitionKey;

@DynamoDbImmutable(builder = Payment.Builder.class)
public final class Payment {

  private final String id;                // HASH key
  private final PaymentStatus status;     // 결제 상태
  private final Instant createdAt;
  private final Instant updatedAt;
  private final Long ver;

  // === 결제의 도메인 연결(최소) ===
  private final String orderId;
  private final String productId;
  private final Long productQuantity;

  // === 결제 원장(ledger) ===
  private final BigDecimal amount;        // 결제 승인/환불 기준 금액
  private final String currency;

  // === PG 정보 ===
  private final PaymentProvider provider;
  private final String paymentMethod;

  private final String paymentIntentId;
  private final String receiptUrl;
  private final String paymentKeyId;
  private final String providerStatus;
  private final Instant approvedAt;

  // === 환불 상태 ===
  private final RefundStatus refundStatus;
  private final Instant refundRequestedAt;
  private final Instant refundProcessedAt;   // PROCESSING으로 전이한 시각(락 역할)
  private final Instant refundCompletedAt;   // SUCCEEDED/FAILED 확정 시각
  private final String refundReason;         // cancelReason code or PG reason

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

  @DynamoDbAttribute("productQuantity")
  public Long getProductQuantity() { return productQuantity; }

  @DynamoDbAttribute("amount")
  public BigDecimal getAmount() { return amount; }

  @DynamoDbAttribute("currency")
  public String getCurrency() { return currency; }

  @DynamoDbAttribute("provider")
  @DynamoDbConvertedBy(PaymentProviderConverter.class)
  public PaymentProvider getProvider() { return provider; }

  @DynamoDbAttribute("paymentIntentId")
  public String getPaymentIntentId() { return paymentIntentId; }

  @DynamoDbAttribute("paymentMethod")
  public String getPaymentMethod() { return paymentMethod; }

  @DynamoDbAttribute("receiptUrl")
  public String getReceiptUrl() { return receiptUrl; }

  @DynamoDbAttribute("paymentKeyId")
  public String getPaymentKeyId() { return paymentKeyId; }

  @DynamoDbAttribute("providerStatus")
  public String getProviderStatus() { return providerStatus; }

  @DynamoDbAttribute("approvedAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  public Instant getApprovedAt() { return approvedAt; }

  @DynamoDbAttribute("refundStatus")
  @DynamoDbConvertedBy(RefundStatusConverter.class)
  public RefundStatus getRefundStatus() { return refundStatus; }

  @DynamoDbAttribute("refundRequestedAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  public Instant getRefundRequestedAt() { return refundRequestedAt; }

  @DynamoDbAttribute("refundProcessedAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  public Instant getRefundProcessedAt() { return refundProcessedAt; }

  @DynamoDbAttribute("refundCompletedAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  public Instant getRefundCompletedAt() { return refundCompletedAt; }

  @DynamoDbAttribute("refundReason")
  public String getRefundReason() { return refundReason; }

  public Payment(
      String id,
      PaymentStatus status,
      Instant createdAt,
      Instant updatedAt,
      Long ver,

      String orderId,
      String productId,
      Long productQuantity,

      BigDecimal amount,
      String currency,

      PaymentProvider provider,
      String paymentMethod,
      String paymentIntentId,
      String receiptUrl,
      String paymentKeyId,
      Instant approvedAt,
      String providerStatus,

      RefundStatus refundStatus,
      Instant refundRequestedAt,
      Instant refundProcessedAt,
      Instant refundCompletedAt,
      String refundReason
  ) {
    this.id = id;
    this.status = status;
    this.createdAt = createdAt;
    this.updatedAt = updatedAt;
    this.ver = ver;

    this.orderId = orderId;
    this.productId = productId;
    this.productQuantity = productQuantity;

    this.amount = amount;
    this.currency = currency;

    this.provider = provider;
    this.paymentMethod = paymentMethod;
    this.paymentIntentId = paymentIntentId;
    this.receiptUrl = receiptUrl;
    this.paymentKeyId = paymentKeyId;
    this.approvedAt = approvedAt;
    this.providerStatus = providerStatus;

    this.refundStatus = refundStatus;
    this.refundRequestedAt = refundRequestedAt;
    this.refundProcessedAt = refundProcessedAt;
    this.refundCompletedAt = refundCompletedAt;
    this.refundReason = refundReason;
  }

  public static final class Builder {
    private String id;
    private PaymentStatus status;
    private Instant createdAt;
    private Instant updatedAt;
    private Long ver;

    private String orderId;
    private String productId;
    private Long productQuantity;

    private BigDecimal amount;
    private String currency;

    private PaymentProvider provider;
    private String paymentMethod;
    private String paymentIntentId;
    private String receiptUrl;
    private String paymentKeyId;
    private String providerStatus;
    private Instant approvedAt;

    private RefundStatus refundStatus;
    private Instant refundRequestedAt;
    private Instant refundProcessedAt;
    private Instant refundCompletedAt;
    private String refundReason;

    public Builder id(String v) { this.id = v; return this; }
    public Builder status(PaymentStatus v) { this.status = v; return this; }
    public Builder createdAt(Instant v) { this.createdAt = v; return this; }
    public Builder updatedAt(Instant v) { this.updatedAt = v; return this; }
    public Builder ver(Long v) { this.ver = v; return this; }

    public Builder orderId(String v) { this.orderId = v; return this; }
    public Builder productId(String v) { this.productId = v; return this; }
    public Builder productQuantity(Long v) { this.productQuantity = v; return this; }

    public Builder amount(BigDecimal v) { this.amount = v; return this; }
    public Builder currency(String v) { this.currency = v; return this; }

    public Builder provider(PaymentProvider v) { this.provider = v; return this; }
    public Builder paymentIntentId(String v) { this.paymentIntentId = v; return this; }
    public Builder paymentMethod(String v) { this.paymentMethod = v; return this; }
    public Builder receiptUrl(String v) { this.receiptUrl = v; return this; }
    public Builder paymentKeyId(String v) { this.paymentKeyId = v; return this; }
    public Builder providerStatus(String v) { this.providerStatus = v; return this; }
    public Builder approvedAt(Instant v) { this.approvedAt = v; return this; }

    public Builder refundStatus(RefundStatus v) { this.refundStatus = v; return this; }
    public Builder refundRequestedAt(Instant v) { this.refundRequestedAt = v; return this; }
    public Builder refundProcessedAt(Instant v) { this.refundProcessedAt = v; return this; }
    public Builder refundCompletedAt(Instant v) { this.refundCompletedAt = v; return this; }
    public Builder refundReason(String v) { this.refundReason = v; return this; }

    public static Builder builder() { return new Builder(); }

    public Payment build() {
      return new Payment(
          id, status, createdAt, updatedAt, ver,
          orderId, productId, productQuantity,
          amount, currency,
          provider, paymentIntentId, receiptUrl, paymentKeyId, paymentMethod,
          approvedAt, providerStatus, refundStatus, refundRequestedAt,
          refundProcessedAt, refundCompletedAt, refundReason
      );
    }
  }
}
