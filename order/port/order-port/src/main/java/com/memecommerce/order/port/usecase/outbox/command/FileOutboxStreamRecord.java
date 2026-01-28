package com.memecommerce.order.port.usecase.outbox.command;

import java.util.Map;

public record FileOutboxStreamRecord(
    String id, String fileId, String type, String status, Map<String, Object> payload, Long createdAt) {

}
