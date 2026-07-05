package com.memecommerce.promotion.port.consumer.event.usecase.message;

import java.util.Map;

public record PromotionOutboxConsumeCommandMessage(
    String messageId,
    String receiptHandle,
    String rawBody,
    Map<String, Object> envelope
) {}
