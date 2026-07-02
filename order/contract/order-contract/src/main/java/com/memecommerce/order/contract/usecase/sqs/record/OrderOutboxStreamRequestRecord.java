package com.memecommerce.order.contract.usecase.sqs.record;

import java.util.Map;

public record OrderOutboxStreamRequestRecord(
    String id,
    String orderId,
    String type,
    String status,
    Map<String, Object> payload,
    Long createdAt
) {}
