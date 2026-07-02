package com.memecommerce.emoji.entitlement.domain.factory;

import com.memecommerce.emoji.entitlement.domain.entity.EmojiEntitlement;
import com.memecommerce.emoji.entitlement.domain.entity.EmojiEntitlementStatus;
import java.time.Instant;

public final class EmojiEntitlementFactory {
  private EmojiEntitlementFactory() {
  }

  public static EmojiEntitlement of(
      String orderId,
      String emojiPackId,
      String paymentId,
      String userSub,
      String purchaseIdempotencyKey,
      Instant now) {
    return EmojiEntitlement.builder()
        .id(EmojiEntitlement.idOf(orderId))
        .orderId(orderId)
        .emojiPackId(emojiPackId)
        .paymentId(paymentId)
        .userSub(userSub)
        .idempotencyKey(purchaseIdempotencyKey)
        .createdAt(now)
        .updatedAt(now)
        .purchasedAt(now)
        .status(EmojiEntitlementStatus.OWNED)
        .ver(0L)
        .build();
  }
}
