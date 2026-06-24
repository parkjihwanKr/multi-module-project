package com.memecommerce.payment.infra.ddb.entity;

import com.memecommerce.payment.domain.entity.Payment;
import com.memecommerce.payment.domain.entity.PaymentProvider;
import com.memecommerce.payment.domain.entity.PaymentProviderStatus;
import com.memecommerce.payment.domain.entity.PaymentStatus;
import com.memecommerce.payment.domain.entity.PaymentTargetType;
import com.memecommerce.payment.domain.entity.RefundStatus;
import com.memecommerce.payment.infra.ddb.converter.PaymentProviderConverter;
import com.memecommerce.payment.infra.ddb.converter.PaymentProviderStatusConverter;
import com.memecommerce.payment.infra.ddb.converter.PaymentStatusConverter;
import com.memecommerce.payment.infra.ddb.converter.PaymentTargetTypeConverter;
import com.memecommerce.payment.infra.ddb.converter.RefundStatusConverter;
import com.memecommerce.platform.aws.ddb.converter.InstantEpochMillisConverter;
import java.math.BigDecimal;
import java.time.Instant;
import software.amazon.awssdk.enhanced.dynamodb.extensions.annotations.DynamoDbVersionAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbConvertedBy;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbImmutable;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSecondaryPartitionKey;

@DynamoDbImmutable(builder = PaymentDdbEntity.Builder.class)
public final class PaymentDdbEntity {

  public static final String PAYMENT_KEY_ID_INDEX = "paymentKeyIdIndex";

  private final String id;
  private final PaymentTargetType targetType;
  private final String targetId;
  private final PaymentStatus status;
  private final Instant createdAt;
  private final Instant updatedAt;
  private final Long ver;

  private final String itemTargetId;
  private final Long productQty;

  private final BigDecimal amount;
  private final String currency;

  private final PaymentProvider provider;
  private final String paymentMethod;
  private final String paymentIntentId;
  private final String receiptUrl;
  private final String paymentKeyId;
  private final PaymentProviderStatus providerStatus;
  private final Instant approvedAt;

  private final RefundStatus refundStatus;
  private final Instant refundRequestedAt;
  private final Instant refundProcessedAt;
  private final Instant refundCompletedAt;
  private final String refundReason;

  private PaymentDdbEntity(
      String id,
      PaymentTargetType targetType,
      String targetId,
      PaymentStatus status,
      Instant createdAt,
      Instant updatedAt,
      Long ver,
      String itemTargetId,
      Long productQty,
      BigDecimal amount,
      String currency,
      PaymentProvider provider,
      String paymentMethod,
      String paymentIntentId,
      String receiptUrl,
      String paymentKeyId,
      Instant approvedAt,
      PaymentProviderStatus providerStatus,
      RefundStatus refundStatus,
      Instant refundRequestedAt,
      Instant refundProcessedAt,
      Instant refundCompletedAt,
      String refundReason
  ) {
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

  public static PaymentDdbEntity from(Payment domain) {
    return builder()
        .id(domain.getId())
        .targetType(domain.getTargetType())
        .targetId(domain.getTargetId())
        .status(domain.getStatus())
        .createdAt(domain.getCreatedAt())
        .updatedAt(domain.getUpdatedAt())
        .ver(domain.getVer())
        .itemTargetId(domain.getItemTargetId())
        .productQty(domain.getproductQty())
        .amount(domain.getAmount())
        .currency(domain.getCurrency())
        .provider(domain.getProvider())
        .paymentMethod(domain.getPaymentMethod())
        .paymentIntentId(domain.getPaymentIntentId())
        .receiptUrl(domain.getReceiptUrl())
        .paymentKeyId(domain.getPaymentKeyId())
        .providerStatus(domain.getProviderStatus())
        .approvedAt(domain.getApprovedAt())
        .refundStatus(domain.getRefundStatus())
        .refundRequestedAt(domain.getRefundRequestedAt())
        .refundProcessedAt(domain.getRefundProcessedAt())
        .refundCompletedAt(domain.getRefundCompletedAt())
        .refundReason(domain.getRefundReason())
        .build();
  }

  public Payment toDomain() {
    return Payment.builder()
        .id(id)
        .targetType(targetType)
        .targetId(targetId)
        .status(status)
        .createdAt(createdAt)
        .updatedAt(updatedAt)
        .ver(ver)
        .itemTargetId(itemTargetId)
        .productQty(productQty)
        .amount(amount)
        .currency(currency)
        .provider(provider)
        .paymentMethod(paymentMethod)
        .paymentIntentId(paymentIntentId)
        .receiptUrl(receiptUrl)
        .paymentKeyId(paymentKeyId)
        .providerStatus(providerStatus)
        .approvedAt(approvedAt)
        .refundStatus(refundStatus)
        .refundRequestedAt(refundRequestedAt)
        .refundProcessedAt(refundProcessedAt)
        .refundCompletedAt(refundCompletedAt)
        .refundReason(refundReason)
        .build();
  }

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

  public Long getProductQty() { return productQty; }

  @DynamoDbAttribute("amount")
  public BigDecimal getAmount() { return amount; }

  @DynamoDbAttribute("currency")
  public String getCurrency() { return currency; }

  @DynamoDbAttribute("provider")
  @DynamoDbConvertedBy(PaymentProviderConverter.class)
  public PaymentProvider getProvider() { return provider; }

  @DynamoDbAttribute("paymentMethod")
  public String getPaymentMethod() { return paymentMethod; }

  @DynamoDbAttribute("paymentIntentId")
  public String getPaymentIntentId() { return paymentIntentId; }

  @DynamoDbAttribute("receiptUrl")
  public String getReceiptUrl() { return receiptUrl; }

  @DynamoDbAttribute("paymentKeyId")
  @DynamoDbSecondaryPartitionKey(indexNames = { PAYMENT_KEY_ID_INDEX })
  public String getPaymentKeyId() { return paymentKeyId; }

  @DynamoDbAttribute("providerStatus")
  @DynamoDbConvertedBy(PaymentProviderStatusConverter.class)
  public PaymentProviderStatus getProviderStatus() { return providerStatus; }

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

  public static Builder builder() {
    return new Builder();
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

    public Builder() {
    }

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
    public Builder paymentMethod(String v) { this.paymentMethod = v; return this; }
    public Builder paymentIntentId(String v) { this.paymentIntentId = v; return this; }
    public Builder receiptUrl(String v) { this.receiptUrl = v; return this; }
    public Builder paymentKeyId(String v) { this.paymentKeyId = v; return this; }
    public Builder providerStatus(PaymentProviderStatus v) { this.providerStatus = v; return this; }
    public Builder approvedAt(Instant v) { this.approvedAt = v; return this; }

    public Builder refundStatus(RefundStatus v) { this.refundStatus = v; return this; }
    public Builder refundRequestedAt(Instant v) { this.refundRequestedAt = v; return this; }
    public Builder refundProcessedAt(Instant v) { this.refundProcessedAt = v; return this; }
    public Builder refundCompletedAt(Instant v) { this.refundCompletedAt = v; return this; }
    public Builder refundReason(String v) { this.refundReason = v; return this; }

    public PaymentDdbEntity build() {
      return new PaymentDdbEntity(
          id,
          targetType,
          targetId,
          status,
          createdAt,
          updatedAt,
          ver,
          itemTargetId,
          productQty,
          amount,
          currency,
          provider,
          paymentMethod,
          paymentIntentId,
          receiptUrl,
          paymentKeyId,
          approvedAt,
          providerStatus,
          refundStatus,
          refundRequestedAt,
          refundProcessedAt,
          refundCompletedAt,
          refundReason
      );
    }
  }
}