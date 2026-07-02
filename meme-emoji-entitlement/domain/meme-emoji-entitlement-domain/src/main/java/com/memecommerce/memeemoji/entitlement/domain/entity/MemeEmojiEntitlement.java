package com.memecommerce.memeemoji.entitlement.domain.entity;

import java.time.Instant;

public final class MemeEmojiEntitlement {
  public static final String ID_PREFIX = "MEME_EMOJI_ENTITLEMENT#";

  private final String id;
  private final String userSub;
  private final String memeEmojiPackId;
  private final String orderId;
  private final String paymentId;
  private final MemeEmojiEntitlementStatus status;
  private final Instant purchasedAt;
  private final Instant refundRequestedAt;
  private final Instant refundedAt;
  private final MemeEmojiPackRefundReason memeEmojiPackRefundReason;
  private final String purchaseIdempotencyKey;
  private final String refundIdempotencyKey;
  private final Instant createdAt;
  private final Instant updatedAt;
  private final Long ver;

  private MemeEmojiEntitlement(String id, String userSub, String memeEmojiPackId, String orderId,
      String paymentId, MemeEmojiEntitlementStatus status, Instant purchasedAt,
      Instant refundRequestedAt, Instant refundedAt,
      MemeEmojiPackRefundReason memeEmojiPackRefundReason, String purchaseIdempotencyKey,
      String refundIdempotencyKey, Instant createdAt, Instant updatedAt, Long ver) {
    this.id = id;
    this.userSub = userSub;
    this.memeEmojiPackId = memeEmojiPackId;
    this.orderId = orderId;
    this.paymentId = paymentId;
    this.status = status;
    this.purchasedAt = purchasedAt;
    this.refundRequestedAt = refundRequestedAt;
    this.refundedAt = refundedAt;
    this.memeEmojiPackRefundReason = memeEmojiPackRefundReason;
    this.purchaseIdempotencyKey = purchaseIdempotencyKey;
    this.refundIdempotencyKey = refundIdempotencyKey;
    this.createdAt = createdAt;
    this.updatedAt = updatedAt;
    this.ver = ver;
  }

  public static String idOf(String orderId) {
    if (orderId == null || orderId.isBlank()) {
      throw new IllegalArgumentException("orderId must not be blank");
    }
    return ID_PREFIX + orderId.trim();
  }

  public static String userSubStatusOf(String userSub, MemeEmojiEntitlementStatus status) {
    if (userSub == null || userSub.isBlank()) {
      throw new IllegalArgumentException("userSub must not be blank");
    }
    if (status == null) {
      throw new IllegalArgumentException("status must not be null");
    }
    return userSub.trim() + "#" + status.getCode();
  }

  public String getId() { return id; }
  public String getUserSub() { return userSub; }
  public String getMemeEmojiPackId() { return memeEmojiPackId; }
  public String getOrderId() { return orderId; }
  public String getPaymentId() { return paymentId; }
  public MemeEmojiEntitlementStatus getStatus() { return status; }
  public Instant getPurchasedAt() { return purchasedAt; }
  public Instant getRefundRequestedAt() { return refundRequestedAt; }
  public Instant getRefundedAt() { return refundedAt; }
  public MemeEmojiPackRefundReason getMemeEmojiPackRefundReason() {
    return memeEmojiPackRefundReason;
  }
  public String getPurchaseIdempotencyKey() { return purchaseIdempotencyKey; }
  public String getRefundIdempotencyKey() { return refundIdempotencyKey; }
  public Instant getCreatedAt() { return createdAt; }
  public Instant getUpdatedAt() { return updatedAt; }
  public Long getVer() { return ver; }

  public static Builder builder() {
    return new Builder();
  }

  public Builder toBuilder() {
    return builder()
        .id(id)
        .userSub(userSub)
        .memeEmojiPackId(memeEmojiPackId)
        .orderId(orderId)
        .paymentId(paymentId)
        .status(status)
        .purchasedAt(purchasedAt)
        .refundRequestedAt(refundRequestedAt)
        .refundedAt(refundedAt)
        .memeEmojiPackRefundReason(memeEmojiPackRefundReason)
        .purchaseIdempotencyKey(purchaseIdempotencyKey)
        .refundIdempotencyKey(refundIdempotencyKey)
        .createdAt(createdAt)
        .updatedAt(updatedAt)
        .ver(ver);
  }

  public static final class Builder {
    private String id;
    private String userSub;
    private String memeEmojiPackId;
    private String orderId;
    private String paymentId;
    private MemeEmojiEntitlementStatus status;
    private Instant purchasedAt;
    private Instant refundRequestedAt;
    private Instant refundedAt;
    private MemeEmojiPackRefundReason memeEmojiPackRefundReason;
    private String purchaseIdempotencyKey;
    private String refundIdempotencyKey;
    private Instant createdAt;
    private Instant updatedAt;
    private Long ver;

    public Builder() {
    }

    public Builder id(String v) { this.id = v; return this; }
    public Builder userSub(String v) { this.userSub = v; return this; }
    public Builder memeEmojiPackId(String v) { this.memeEmojiPackId = v; return this; }
    public Builder orderId(String v) { this.orderId = v; return this; }
    public Builder paymentId(String v) { this.paymentId = v; return this; }
    public Builder status(MemeEmojiEntitlementStatus v) { this.status = v; return this; }
    public Builder purchasedAt(Instant v) { this.purchasedAt = v; return this; }
    public Builder refundRequestedAt(Instant v) { this.refundRequestedAt = v; return this; }
    public Builder refundedAt(Instant v) { this.refundedAt = v; return this; }
    public Builder memeEmojiPackRefundReason(MemeEmojiPackRefundReason v) {
      this.memeEmojiPackRefundReason = v;
      return this;
    }
    public Builder purchaseIdempotencyKey(String v) {
      this.purchaseIdempotencyKey = v;
      return this;
    }
    public Builder refundIdempotencyKey(String v) {
      this.refundIdempotencyKey = v;
      return this;
    }
    public Builder createdAt(Instant v) { this.createdAt = v; return this; }
    public Builder updatedAt(Instant v) { this.updatedAt = v; return this; }
    public Builder ver(Long v) { this.ver = v; return this; }

    public MemeEmojiEntitlement build() {
      return new MemeEmojiEntitlement(
          id,
          userSub,
          memeEmojiPackId,
          orderId,
          paymentId,
          status,
          purchasedAt,
          refundRequestedAt,
          refundedAt,
          memeEmojiPackRefundReason,
          purchaseIdempotencyKey,
          refundIdempotencyKey,
          createdAt,
          updatedAt,
          ver
      );
    }
  }
}
