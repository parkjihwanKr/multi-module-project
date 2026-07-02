package com.memecommerce.memeemoji.entitlement.domain.factory;

import com.memecommerce.memeemoji.entitlement.domain.entity.MemeEmojiEntitlement;
import com.memecommerce.memeemoji.entitlement.domain.entity.MemeEmojiEntitlementStatus;
import java.time.Instant;

public final class MemeEmojiEntitlementFactory {
  public static MemeEmojiEntitlement of(
      String orderId,
      String memeEmojiPackId,
      String paymentId,
      String sub,
      String purchaseIdempotencyKey,
      Instant now) {
    return MemeEmojiEntitlement.builder()
        .id(MemeEmojiEntitlement.idOf(orderId))
        .orderId(orderId)
        .memeEmojiPackId(memeEmojiPackId)
        .paymentId(paymentId)
        .userSub(sub)
        .purchaseIdempotencyKey(purchaseIdempotencyKey)
        .createdAt(now)
        .updatedAt(now)
        .purchasedAt(now)
        .status(MemeEmojiEntitlementStatus.OWNED)
        .ver(0L)
        .build();
  }
}
