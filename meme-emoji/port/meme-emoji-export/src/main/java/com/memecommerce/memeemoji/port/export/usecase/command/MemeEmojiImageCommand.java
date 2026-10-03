package com.memecommerce.memeemoji.port.export.usecase.command;

import java.time.Instant;
import lombok.Getter;

@Getter
public final class MemeEmojiImageCommand {
  private final String fileId;
  private final String bucket;
  private final String key;
  private final String contentType;
  private final Long size;
  private final boolean primary;
  private final Instant createdAt;
  private final Instant updatedAt;
  private MemeEmojiImageCommand(String fileId, String bucket, String key, String contentType,
      Long size, boolean primary, Instant createdAt, Instant updatedAt) {
    this.fileId = fileId; this.bucket = bucket; this.key = key; this.contentType = contentType;
    this.size = size; this.primary = primary; this.createdAt = createdAt; this.updatedAt = updatedAt;
  }
  public static MemeEmojiImageCommand of(String fileId, String bucket, String key, String contentType,
      Long size, boolean primary, Instant createdAt, Instant updatedAt) {
    return new MemeEmojiImageCommand(fileId, bucket, key, contentType, size, primary, createdAt, updatedAt);
  }
}
