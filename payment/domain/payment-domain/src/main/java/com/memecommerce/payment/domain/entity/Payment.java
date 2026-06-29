package com.memecommerce.payment.domain.entity;

import java.math.BigDecimal;
import java.time.Instant;

public final class Payment {
  // targetType + targetId
  // PROMOTION#promotionId, ORDER#orderId, MEME_EMOJI#memeEmojiId, EMOJI#emojiId
  private final String id;
  // PROMOTION#, PRODUCT#, MEME_EMOJI#, EMOJI#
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

  public Payment(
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

  public String getId() {
    return id;
  }

  public PaymentTargetType getTargetType() {
    return targetType;
  }

  public String getTargetId() {
    return targetId;
  }

  public PaymentStatus getStatus() {
    return status;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }

  public Instant getUpdatedAt() {
    return updatedAt;
  }

  public Long getVer() {
    return ver;
  }

  public String getItemTargetId() {
    return itemTargetId;
  }

  /**
   * 기존 호출부 호환을 위해 레거시 getter 이름을 유지한다.
   */
  public Long getproductQty() {
    return productQty;
  }

  /**
   * 신규 코드에서 사용할 수 있는 정상 JavaBean 스타일 getter.
   */
  public Long getProductQty() {
    return productQty;
  }

  public BigDecimal getAmount() {
    return amount;
  }

  public String getCurrency() {
    return currency;
  }

  public PaymentProvider getProvider() {
    return provider;
  }

  public String getPaymentMethod() {
    return paymentMethod;
  }

  public String getPaymentIntentId() {
    return paymentIntentId;
  }

  public String getReceiptUrl() {
    return receiptUrl;
  }

  public String getPaymentKeyId() {
    return paymentKeyId;
  }

  public PaymentProviderStatus getProviderStatus() {
    return providerStatus;
  }

  public String getProviderStatusCode() {
    return providerStatus == null ? null : providerStatus.getCode();
  }

  public Instant getApprovedAt() {
    return approvedAt;
  }

  public RefundStatus getRefundStatus() {
    return refundStatus;
  }

  public Instant getRefundRequestedAt() {
    return refundRequestedAt;
  }

  public Instant getRefundProcessedAt() {
    return refundProcessedAt;
  }

  public Instant getRefundCompletedAt() {
    return refundCompletedAt;
  }

  public String getRefundReason() {
    return refundReason;
  }

  public static Builder builder() {
    return new Builder();
  }

  public Builder toBuilder() {
    return builder()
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
        .refundReason(refundReason);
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

    public Payment build() {
      return new Payment(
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