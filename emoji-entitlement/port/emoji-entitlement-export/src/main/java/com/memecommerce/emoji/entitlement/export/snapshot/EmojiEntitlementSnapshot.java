package com.memecommerce.emoji.entitlement.export.snapshot;

import java.time.Instant;
import lombok.Builder;
import lombok.Getter;

@Getter
public class EmojiEntitlementSnapshot {
  private final String id;
  private final String userSub;
  private final String emojiPackId;
  private final String orderId;
  private final String paymentId;
  private final String status;
  private final String purchasedAt;
  private final String refundRequestedAt;
  private final String refundedAt;
  private final String refundReason;
  private final String purchaseIdempotencyKey;
  private final String refundIdempotencyKey;

  @Builder
  private EmojiEntitlementSnapshot(
      String id,
      String userSub,
      String emojiPackId,
      String orderId,
      String paymentId,
      String status,
      String purchasedAt,
      String refundRequestedAt,
      String refundedAt,
      String refundReason,
      String purchaseIdempotencyKey,
      String refundIdempotencyKey) {
    this.id = id;
    this.userSub = userSub;
    this.emojiPackId = emojiPackId;
    this.orderId = orderId;
    this.paymentId = paymentId;
    this.status = status;
    this.purchasedAt = purchasedAt;
    this.refundRequestedAt = refundRequestedAt;
    this.refundedAt = refundedAt;
    this.refundReason = refundReason;
    this.purchaseIdempotencyKey = purchaseIdempotencyKey;
    this.refundIdempotencyKey = refundIdempotencyKey;
  }

  public static EmojiEntitlementSnapshot of(
      String id,
      String userSub,
      String emojiPackId,
      String orderId,
      String paymentId,
      String status,
      String purchasedAt,
      String refundRequestedAt,
      String refundedAt,
      String refundReason,
      String purchaseIdempotencyKey,
      String refundIdempotencyKey) {
    return EmojiEntitlementSnapshot.builder()
        .id(id)
        .userSub(userSub)
        .emojiPackId(emojiPackId)
        .orderId(orderId)
        .paymentId(paymentId)
        .status(status)
        .purchasedAt(purchasedAt)
        .refundRequestedAt(refundRequestedAt)
        .refundedAt(refundedAt)
        .refundReason(refundReason)
        .purchaseIdempotencyKey(purchaseIdempotencyKey)
        .refundIdempotencyKey(refundIdempotencyKey)
        .build();
  }
  public static String isoInstant(Instant value) {
    return value == null ? null : value.toString();
  }
}
