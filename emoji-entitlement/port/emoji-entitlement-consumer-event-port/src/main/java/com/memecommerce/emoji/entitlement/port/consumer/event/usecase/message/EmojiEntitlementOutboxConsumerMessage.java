package com.memecommerce.emoji.entitlement.port.consumer.event.usecase.message;

public record EmojiEntitlementOutboxConsumerMessage(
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
