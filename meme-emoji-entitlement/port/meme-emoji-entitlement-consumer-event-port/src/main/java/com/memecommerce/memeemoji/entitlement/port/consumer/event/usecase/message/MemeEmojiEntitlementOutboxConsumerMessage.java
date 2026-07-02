package com.memecommerce.memeemoji.entitlement.port.consumer.event.usecase.message;

public record MemeEmojiEntitlementOutboxConsumerMessage(
    String id,
    String type,
    String status,
    String orderId,
    String memeEmojiPackId,
    String paymentId,
    String userSub,
    String purchaseIdempotencyKey,
    String payload,
    Long createdAt) {}