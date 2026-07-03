package com.memecommerce.order.port.consumer.event.usecase.message;

import java.util.Map;

public record OrderOutboxConsumeCommandMessage(
    String messageId,
    String receiptHandle,
    String rawBody,
    Map<String, Object> envelope
) {}
