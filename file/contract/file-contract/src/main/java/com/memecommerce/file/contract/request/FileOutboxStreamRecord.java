package com.memecommerce.file.contract.request;

import java.util.Map;

public record FileOutboxStreamRecord(
    String id,
    String fileId,
    String type,
    String status,
    Map<String, Object> payload,
    Long createdAt) {}
