package com.memecommerce.payment.domain.entity;

import java.math.BigDecimal;
import java.time.Instant;

public final class Payment {
  // ORDER#orderId
  private final String id;
  // PRODUCT, PROMOTION, EMOJI, MEME_EMOJI
  private final PaymentItemTargetType itemTargetType;
  // orderId
  private final String targetId;
  private final String sub;
  private final PaymentStatus status;
  private final Instant createdAt;
  private final Instant updatedAt;
  private final Long ver;

  // productId, promotionId, emojiId, memeEmojiId
  private final String targetItemId;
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
  private final Long requestedRefundAmount;

  public Payment(
      String id,
      PaymentItemTargetType itemTargetType,
      String targetId,
      String sub,
      PaymentStatus status,
      Instant createdAt,
      Instant updatedAt,
      Long ver,
      String targetItemId,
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
      String refundReason, Long requestedRefundAmount) {
    this.id = id;
    this.itemTargetType = itemTargetType;
    this.targetId = targetId;
    this.sub = sub;
    this.status = status;
    this.createdAt = createdAt;
    this.updatedAt = updatedAt;
    this.ver = ver;
    this.targetItemId = targetItemId;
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
    this.requestedRefundAmount = requestedRefundAmount;
  }

  public String getId() {
    return id;
  }

  public PaymentItemTargetType getItemTargetType() {
    return itemTargetType;
  }

  public String getTargetId() {
    return targetId;
  }

  public String getSub() {
    return sub;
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

  public String getTargetItemId() {
    return targetItemId;
  }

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

  public Long getRequestedRefundAmount() {
    return requestedRefundAmount;
  }

  public Builder toBuilder() {
    return builder()
        .id(id)
        .itemTargetType(itemTargetType)
        .targetId(targetId)
        .sub(sub)
        .status(status)
        .createdAt(createdAt)
        .updatedAt(updatedAt)
        .ver(ver)
        .targetItemId(targetItemId)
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
        .refundReason(refundReason).requestedRefundAmount(requestedRefundAmount);
  }

  public static final class Builder {
    private String id;
    private PaymentItemTargetType itemTargetType;
    private String targetId;
    private String sub;
    private PaymentStatus status;
    private Instant createdAt;
    private Instant updatedAt;
    private Long ver;

    private String targetItemId;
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
    private Long requestedRefundAmount;

    public Builder() {}

    public Builder id(String v) {
      this.id = v;
      return this;
    }

    public Builder itemTargetType(PaymentItemTargetType v) {
      this.itemTargetType = v;
      return this;
    }

    public Builder targetId(String v) {
      this.targetId = v;
      return this;
    }

    public Builder sub(String v) {
      this.sub = v;
      return this;
    }

    public Builder status(PaymentStatus v) {
      this.status = v;
      return this;
    }

    public Builder createdAt(Instant v) {
      this.createdAt = v;
      return this;
    }

    public Builder updatedAt(Instant v) {
      this.updatedAt = v;
      return this;
    }

    public Builder ver(Long v) {
      this.ver = v;
      return this;
    }

    public Builder targetItemId(String v) {
      this.targetItemId = v;
      return this;
    }

    public Builder productQty(Long v) {
      this.productQty = v;
      return this;
    }

    public Builder amount(BigDecimal v) {
      this.amount = v;
      return this;
    }

    public Builder currency(String v) {
      this.currency = v;
      return this;
    }

    public Builder provider(PaymentProvider v) {
      this.provider = v;
      return this;
    }

    public Builder paymentMethod(String v) {
      this.paymentMethod = v;
      return this;
    }

    public Builder paymentIntentId(String v) {
      this.paymentIntentId = v;
      return this;
    }

    public Builder receiptUrl(String v) {
      this.receiptUrl = v;
      return this;
    }

    public Builder paymentKeyId(String v) {
      this.paymentKeyId = v;
      return this;
    }

    public Builder providerStatus(PaymentProviderStatus v) {
      this.providerStatus = v;
      return this;
    }

    public Builder providerStatus(String v) {
      this.providerStatus = PaymentProviderStatus.from(v);
      return this;
    }

    public Builder approvedAt(Instant v) {
      this.approvedAt = v;
      return this;
    }

    public Builder refundStatus(RefundStatus v) {
      this.refundStatus = v;
      return this;
    }

    public Builder refundRequestedAt(Instant v) {
      this.refundRequestedAt = v;
      return this;
    }

    public Builder refundProcessedAt(Instant v) {
      this.refundProcessedAt = v;
      return this;
    }

    public Builder refundCompletedAt(Instant v) {
      this.refundCompletedAt = v;
      return this;
    }

    public Builder refundReason(String v) {
      this.refundReason = v;
      return this;
    }

    public Builder requestedRefundAmount(Long value) {
      this.requestedRefundAmount = value;
      return this;
    }

    public Payment build() {
      return new Payment(
          id,
          itemTargetType,
          targetId,
          sub,
          status,
          createdAt,
          updatedAt,
          ver,
          targetItemId,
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
          refundReason, requestedRefundAmount);
    }
  }
}
