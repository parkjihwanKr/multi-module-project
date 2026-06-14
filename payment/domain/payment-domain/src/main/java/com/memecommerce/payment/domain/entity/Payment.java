package com.memecommerce.payment.domain.entity;

import com.memecommerce.common.entity.InstantEpochMillisConverter;
import java.math.BigDecimal;
import java.time.Instant;
import software.amazon.awssdk.enhanced.dynamodb.extensions.annotations.DynamoDbVersionAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbConvertedBy;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbImmutable;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSecondaryPartitionKey;

@DynamoDbImmutable(builder = Payment.Builder.class)
public final class Payment {

  // PaymentTargetType.paymentId(targetType, targetId): ORDER#{orderId} | PROMOTION#{promotionId} | MEME_EMOJI#{emojiId}
  private final String id;
  private final PaymentTargetType targetType;
  private final String targetId;
  private final PaymentStatus status;     // 寃곗젣 ?곹깭
  private final Instant createdAt;
  private final Instant updatedAt;
  private final Long ver;


  private final String itemTargetId;
  private final Long productQty;

  // 寃곗젣 ?먯옣(ledger)
  private final BigDecimal amount;        // 寃곗젣 ?뱀씤/?섎텋 湲곗? 湲덉븸
  private final String currency;

  // PG ?뺣낫
  private final PaymentProvider provider;
  private final String paymentMethod;

  // order.idempotencyKey
  private final String paymentIntentId;
  private final String receiptUrl;
  // pg?ъ뿉???붽뎄?섎뒗 paymentKey = paymentKeyId
  private final String paymentKeyId;
  private final PaymentProviderStatus providerStatus;
  private final Instant approvedAt;

  // ?섎텋 ?곹깭
  private final RefundStatus refundStatus;
  private final Instant refundRequestedAt;
  private final Instant refundProcessedAt;   // PROCESSING?쇰줈 ?꾩씠???쒓컖(????븷)
  private final Instant refundCompletedAt;   // SUCCEEDED/FAILED ?뺤젙 ?쒓컖
  private final String refundReason;         // cancelReason code or PG reason

  @DynamoDbPartitionKey
  @DynamoDbAttribute("id")
  public String getId() { return id; }

  @DynamoDbAttribute("targetType")
  @DynamoDbConvertedBy(PaymentTargetTypeConverter.class)
  public PaymentTargetType getTargetType() { return targetType; }

  @DynamoDbAttribute("targetId")
  public String getTargetId() { return targetId; }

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

  @DynamoDbAttribute("itemTargetId")
  public String getItemTargetId() { return itemTargetId; }

  @DynamoDbAttribute("productQty")
  public Long getproductQty() { return productQty; }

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
  @DynamoDbSecondaryPartitionKey(indexNames = { "paymentKeyIdIndex" })
  public String getPaymentKeyId() { return paymentKeyId; }

  @DynamoDbAttribute("providerStatus")
  @DynamoDbConvertedBy(PaymentProviderStatusConverter.class)
  public PaymentProviderStatus getProviderStatus() { return providerStatus; }

  public String getProviderStatusCode() {
    return providerStatus == null ? null : providerStatus.getCode();
  }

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
      PaymentTargetType targetType,
      String targetId,
      PaymentStatus status, Instant createdAt, Instant updatedAt, Long ver,
      String itemTargetId, Long productQty, BigDecimal amount,
      String currency, PaymentProvider provider, String paymentMethod, String paymentIntentId,
      String receiptUrl, String paymentKeyId, Instant approvedAt, PaymentProviderStatus providerStatus,
      RefundStatus refundStatus, Instant refundRequestedAt, Instant refundProcessedAt,
      Instant refundCompletedAt, String refundReason) {
    this.id = id;
    this.targetType = targetType;
    this.targetId = targetId;
    this.status = status;
    this.createdAt = createdAt;
    this.updatedAt = updatedAt;
    this.ver = ver;

    this.itemTargetId = itemTargetId;
    this.productQty = productQty;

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
    private PaymentTargetType targetType;
    private String targetId;
    private PaymentStatus status;
    private Instant createdAt;
    private Instant updatedAt;
    private Long ver;

    private String itemTargetId;
    private Long productQty;

    private BigDecimal amount;
    private String currency;

    private PaymentProvider provider;
    private String paymentMethod;
    private String paymentIntentId;
    private String receiptUrl;
    private String paymentKeyId;
    private PaymentProviderStatus providerStatus;
    private Instant approvedAt;

    private RefundStatus refundStatus;
    private Instant refundRequestedAt;
    private Instant refundProcessedAt;
    private Instant refundCompletedAt;
    private String refundReason;

    public Builder id(String v) { this.id = v; return this; }
    public Builder targetType(PaymentTargetType v) { this.targetType = v; return this; }
    public Builder targetId(String v) { this.targetId = v; return this; }
    public Builder status(PaymentStatus v) { this.status = v; return this; }
    public Builder createdAt(Instant v) { this.createdAt = v; return this; }
    public Builder updatedAt(Instant v) { this.updatedAt = v; return this; }
    public Builder ver(Long v) { this.ver = v; return this; }

    public Builder itemTargetId(String v) { this.itemTargetId = v; return this; }
    public Builder productQty(Long v) { this.productQty = v; return this; }

    public Builder amount(BigDecimal v) { this.amount = v; return this; }
    public Builder currency(String v) { this.currency = v; return this; }

    public Builder provider(PaymentProvider v) { this.provider = v; return this; }
    public Builder paymentIntentId(String v) { this.paymentIntentId = v; return this; }
    public Builder paymentMethod(String v) { this.paymentMethod = v; return this; }
    public Builder receiptUrl(String v) { this.receiptUrl = v; return this; }
    public Builder paymentKeyId(String v) { this.paymentKeyId = v; return this; }
    public Builder providerStatus(PaymentProviderStatus v) { this.providerStatus = v; return this; }
    public Builder providerStatus(String v) {
      this.providerStatus = PaymentProviderStatus.from(v);
      return this;
    }
    public Builder approvedAt(Instant v) { this.approvedAt = v; return this; }

    public Builder refundStatus(RefundStatus v) { this.refundStatus = v; return this; }
    public Builder refundRequestedAt(Instant v) { this.refundRequestedAt = v; return this; }
    public Builder refundProcessedAt(Instant v) { this.refundProcessedAt = v; return this; }
    public Builder refundCompletedAt(Instant v) { this.refundCompletedAt = v; return this; }
    public Builder refundReason(String v) { this.refundReason = v; return this; }

    public static Builder builder() { return new Builder(); }

    public Payment build() {
      return new Payment(
          id, targetType, targetId, status, createdAt, updatedAt, ver,
          itemTargetId, productQty,
          amount, currency,
          provider, paymentMethod, paymentIntentId, receiptUrl, paymentKeyId,
          approvedAt, providerStatus, refundStatus, refundRequestedAt,
          refundProcessedAt, refundCompletedAt, refundReason
      );
    }
  }
}
