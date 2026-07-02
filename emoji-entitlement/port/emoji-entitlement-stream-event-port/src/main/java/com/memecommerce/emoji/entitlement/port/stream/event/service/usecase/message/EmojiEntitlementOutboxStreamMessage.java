package com.memecommerce.emoji.entitlement.port.stream.event.service.usecase.message;

public record EmojiEntitlementOutboxStreamMessage(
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
