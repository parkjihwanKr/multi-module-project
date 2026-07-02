package com.memecommerce.order.contract.usecase.sqs.message;

import java.util.Map;

public record OrderOutboxConsumeRequestMessage(
    String messageId,
    String receiptHandle,
    String rawBody,
    Map<String, Object> envelope
) {}
