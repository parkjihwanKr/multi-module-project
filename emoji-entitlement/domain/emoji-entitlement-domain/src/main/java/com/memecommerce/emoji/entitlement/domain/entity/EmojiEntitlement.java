package com.memecommerce.emoji.entitlement.domain.entity;

import java.time.Instant;

public final class EmojiEntitlement {
  public static final String ID_PREFIX = "EMOJI_ENTITLEMENT#";

  private final String id;
  private final String userSub;
  private final String emojiPackId;
  private final String orderId;
  private final String paymentId;
  private final EmojiEntitlementStatus status;
  private final Instant purchasedAt;
  private final Instant refundRequestedAt;
  private final Instant refundedAt;
  private final EmojiPackRefundReason emojiPackRefundReason;
  private final String idempotencyKey;
  private final Instant createdAt;
  private final Instant updatedAt;
  private final Long ver;

  private EmojiEntitlement(String id, String userSub, String emojiPackId, String orderId,
      String paymentId, EmojiEntitlementStatus status, Instant purchasedAt,
      Instant refundRequestedAt, Instant refundedAt,
      EmojiPackRefundReason emojiPackRefundReason, String idempotencyKey, Instant createdAt,
      Instant updatedAt, Long ver) {
    this.id = id;
    this.userSub = userSub;
    this.emojiPackId = emojiPackId;
    this.orderId = orderId;
    this.paymentId = paymentId;
    this.status = status;
    this.purchasedAt = purchasedAt;
    this.refundRequestedAt = refundRequestedAt;
    this.refundedAt = refundedAt;
    this.emojiPackRefundReason = emojiPackRefundReason;
    this.idempotencyKey = idempotencyKey;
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

  public static String userSubStatusOf(String userSub, EmojiEntitlementStatus status) {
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
  public String getEmojiPackId() { return emojiPackId; }
  public String getOrderId() { return orderId; }
  public String getPaymentId() { return paymentId; }
  public EmojiEntitlementStatus getStatus() { return status; }
  public Instant getPurchasedAt() { return purchasedAt; }
  public Instant getRefundRequestedAt() { return refundRequestedAt; }
  public Instant getRefundedAt() { return refundedAt; }
  public EmojiPackRefundReason getEmojiPackRefundReason() { return emojiPackRefundReason; }
  public String getIdempotencyKey() { return idempotencyKey; }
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
        .emojiPackId(emojiPackId)
        .orderId(orderId)
        .paymentId(paymentId)
        .status(status)
        .purchasedAt(purchasedAt)
        .refundRequestedAt(refundRequestedAt)
        .refundedAt(refundedAt)
        .emojiPackRefundReason(emojiPackRefundReason)
        .idempotencyKey(idempotencyKey)
        .createdAt(createdAt)
        .updatedAt(updatedAt)
        .ver(ver);
  }

  public static final class Builder {
    private String id;
    private String userSub;
    private String emojiPackId;
    private String orderId;
    private String paymentId;
    private EmojiEntitlementStatus status;
    private Instant purchasedAt;
    private Instant refundRequestedAt;
    private Instant refundedAt;
    private EmojiPackRefundReason emojiPackRefundReason;
    private String idempotencyKey;
    private Instant createdAt;
    private Instant updatedAt;
    private Long ver;

    public Builder() {
    }

    public Builder id(String v) { this.id = v; return this; }
    public Builder userSub(String v) { this.userSub = v; return this; }
    public Builder emojiPackId(String v) { this.emojiPackId = v; return this; }
    public Builder orderId(String v) { this.orderId = v; return this; }
    public Builder paymentId(String v) { this.paymentId = v; return this; }
    public Builder status(EmojiEntitlementStatus v) { this.status = v; return this; }
    public Builder purchasedAt(Instant v) { this.purchasedAt = v; return this; }
    public Builder refundRequestedAt(Instant v) { this.refundRequestedAt = v; return this; }
    public Builder refundedAt(Instant v) { this.refundedAt = v; return this; }
    public Builder emojiPackRefundReason(EmojiPackRefundReason v) {
      this.emojiPackRefundReason = v;
      return this;
    }
    public Builder idempotencyKey(String v) { this.idempotencyKey = v; return this; }
    public Builder createdAt(Instant v) { this.createdAt = v; return this; }
    public Builder updatedAt(Instant v) { this.updatedAt = v; return this; }
    public Builder ver(Long v) { this.ver = v; return this; }

    public EmojiEntitlement build() {
      return new EmojiEntitlement(
          id,
          userSub,
          emojiPackId,
          orderId,
          paymentId,
          status,
          purchasedAt,
          refundRequestedAt,
          refundedAt,
          emojiPackRefundReason,
          idempotencyKey,
          createdAt,
          updatedAt,
          ver
      );
    }
  }
}
