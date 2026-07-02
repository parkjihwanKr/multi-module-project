package com.memecommerce.memeemoji.entitlement.port.stream.event.usecase.message;

public record MemeEmojiEntitlementOutboxStreamMessage(
    String id,
    String type,
    String status,
    String orderId,
    String emojiPackId,
    String paymentId,
    String userSub,
    String purchaseIdempotencyKey,
    String payload,
    Long createdAt) {}
