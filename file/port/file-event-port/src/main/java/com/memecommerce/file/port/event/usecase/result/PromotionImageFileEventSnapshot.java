package com.memecommerce.file.port.event.usecase.result;

import java.time.Instant;

public record PromotionImageFileEventSnapshot(
    String fileId, String bucket, String key, String contentType, long size, Instant createdAt) {}
