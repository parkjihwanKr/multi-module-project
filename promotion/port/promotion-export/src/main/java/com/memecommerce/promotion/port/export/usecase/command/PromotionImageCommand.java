package com.memecommerce.promotion.port.export.usecase.command;

import java.time.Instant;

public record PromotionImageCommand(
    String fileId, String bucket, String key, String contentType, long size, Instant createdAt) {}
