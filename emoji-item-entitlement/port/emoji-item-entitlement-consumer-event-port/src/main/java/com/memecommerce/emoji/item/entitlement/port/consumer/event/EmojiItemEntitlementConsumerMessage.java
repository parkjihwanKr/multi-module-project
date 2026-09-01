package com.memecommerce.emoji.item.entitlement.port.consumer.event;

import com.memecommerce.common.contract.ValidationAssert;

public record EmojiItemEntitlementConsumerMessage(
    String eventType,
    String orderId,
    String paymentId,
    String userSub,
    String itemType,
    String itemId,
    String idempotencyKey,
    String refundReason,
    Boolean isDerivative
) {
  public EmojiItemEntitlementConsumerMessage {
    eventType = ValidationAssert.requireNonBlank("eventType", eventType).trim().toUpperCase();
    orderId = ValidationAssert.requireNonBlank("orderId", orderId);
    userSub = ValidationAssert.requireNonBlank("userSub", userSub);
    itemType = ValidationAssert.requireNonBlank("itemType", itemType);
    itemId = ValidationAssert.requireNonBlank("itemId", itemId);
    idempotencyKey = ValidationAssert.requireNonBlank("idempotencyKey", idempotencyKey);
    if ("CREATE".equals(eventType)) {
      paymentId = ValidationAssert.requireNonBlank("paymentId", paymentId);
    }
    if ("REFUNDING".equals(eventType) || "REFUNDED".equals(eventType)) {
      refundReason = ValidationAssert.requireNonBlank("refundReason", refundReason);
    }
    if (!"CREATE".equals(eventType) && !"REFUNDING".equals(eventType)
        && !"REFUNDED".equals(eventType)) {
      throw new IllegalArgumentException("unsupported entitlement eventType: " + eventType);
    }
  }
}
