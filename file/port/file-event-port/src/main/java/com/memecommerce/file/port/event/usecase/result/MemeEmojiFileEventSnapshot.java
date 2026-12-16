package com.memecommerce.file.port.event.usecase.result;

import java.time.Instant;

public record MemeEmojiFileEventSnapshot(
    String id, String bucket, String key, String contentType, Instant createdAt, long size) {}
