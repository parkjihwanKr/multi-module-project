package com.memecommerce.memeemoji.domain.entity;

import java.time.Instant;
import lombok.AllArgsConstructor;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbImmutable;

@AllArgsConstructor
@DynamoDbImmutable(builder = MemeEmojiImageRef.Builder.class)
public final class MemeEmojiImageRef {

  private final String fileId;
  private final String bucket;
  private final String key;
  private final String contentType;
  private final Long size;
  private final boolean primary;
  private final Instant createdAt;
  private final Instant updatedAt;
  @DynamoDbAttribute("fileId")
  public String getFileId() { return fileId; }

  @DynamoDbAttribute("bucket")
  public String getBucket() { return bucket; }

  @DynamoDbAttribute("key")
  public String getKey() { return key; }

  @DynamoDbAttribute("contentType")
  public String getContentType() { return contentType; }

  @DynamoDbAttribute("size")
  public Long getSize() { return size; }

  @DynamoDbAttribute("primary")
  public boolean isPrimary() { return primary; }

  @DynamoDbAttribute("createdAt")
  public Instant getCreatedAt() { return createdAt; }
  @DynamoDbAttribute("createdAt")
  public Instant getUpdatedAt() { return updatedAt; }
  public static MemeEmojiImageRef of(
      String fileId, String bucket, String key, String contentType,
      Long size, boolean primary, Instant createdAt, Instant updatedAt) {
    return Builder.builder()
        .fileId(fileId)
        .bucket(bucket)
        .key(key)
        .contentType(contentType)
        .size(size)
        .primary(primary)
        .createdAt(createdAt)
        .updatedAt(updatedAt)
        .build();
  }

  public static final class Builder {
    private String fileId;
    private String bucket;
    private String key;
    private String contentType;
    private Long size;
    private boolean primary;
    private Instant createdAt;
    private Instant updatedAt;
    public Builder() {}

    public static Builder builder() { return new Builder(); }

    public Builder fileId(String v) { this.fileId = v; return this; }

    public Builder bucket(String v) { this.bucket = v; return this; }

    public Builder key(String v) { this.key = v; return this; }

    public Builder contentType(String v) { this.contentType = v; return this; }

    public Builder size(Long v) { this.size = v; return this; }

    public Builder primary(boolean v) { this.primary = v; return this; }

    public Builder createdAt(Instant v) { this.createdAt = v; return this; }

    public Builder updatedAt(Instant v) { this.updatedAt = v; return this; }
    public MemeEmojiImageRef build() {
      return new MemeEmojiImageRef(
          fileId, bucket, key, contentType, size, primary, createdAt, updatedAt);
    }
  }
}
