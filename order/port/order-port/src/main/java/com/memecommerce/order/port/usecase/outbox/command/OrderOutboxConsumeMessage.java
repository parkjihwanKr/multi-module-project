package com.memecommerce.order.port.usecase.outbox.command;

import java.util.Map;

public record OrderOutboxConsumeMessage(
    String messageId,
    String receiptHandle,
    String rawBody,
    Map<String, Object> envelope
) {}
