package com.memecommerce.order.port.usecase.outbox.command;

import java.util.Map;

public record OrderOutboxStreamRecord(
    String id,
    String orderId,
    String type,
    String status,
    Map<String, Object> payload,
    Long createdAt
) {}
