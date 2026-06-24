package com.memecommerce.memeemoji.infra.ddb.entity;

import com.memecommerce.memeemoji.domain.entity.MemeEmojiImageRef;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiImageRefStatus;
import com.memecommerce.platform.aws.ddb.converter.InstantEpochMillisConverter;
import java.time.Instant;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbConvertedBy;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbImmutable;

@DynamoDbImmutable(builder = MemeEmojiImageRefDdbEntity.Builder.class)
public final class MemeEmojiImageRefDdbEntity {

  private final String fileId;
  private final String bucket;
  private final String key;
  private final String contentType;
  private final Long size;
  private final boolean primary;
  private final MemeEmojiImageRefStatus status;
  private final String rejectReason;
  private final Instant createdAt;
  private final Instant updatedAt;

  private MemeEmojiImageRefDdbEntity(
      String fileId,
      String bucket,
      String key,
      String contentType,
      Long size,
      boolean primary,
      MemeEmojiImageRefStatus status,
      String rejectReason,
      Instant createdAt,
      Instant updatedAt
  ) {
    this.fileId = fileId;
    this.bucket = bucket;
    this.key = key;
    this.contentType = contentType;
    this.size = size;
    this.primary = primary;
    this.status = status == null ? MemeEmojiImageRefStatus.PENDING : status;
    this.rejectReason = rejectReason;
    this.createdAt = createdAt;
    this.updatedAt = updatedAt;
  }

  public static MemeEmojiImageRefDdbEntity from(MemeEmojiImageRef domain) {
    return builder()
        .fileId(domain.getFileId())
        .bucket(domain.getBucket())
        .key(domain.getKey())
        .contentType(domain.getContentType())
        .size(domain.getSize())
        .primary(domain.isPrimary())
        .status(domain.getStatus())
        .rejectReason(domain.getRejectReason())
        .createdAt(domain.getCreatedAt())
        .updatedAt(domain.getUpdatedAt())
        .build();
  }

  public MemeEmojiImageRef toDomain() {
    return MemeEmojiImageRef.builder()
        .fileId(fileId)
        .bucket(bucket)
        .key(key)
        .contentType(contentType)
        .size(size)
        .primary(primary)
        .status(status)
        .rejectReason(rejectReason)
        .createdAt(createdAt)
        .updatedAt(updatedAt)
        .build();
  }

  @DynamoDbAttribute("fileId")
  public String getFileId() {
    return fileId;
  }

  @DynamoDbAttribute("bucket")
  public String getBucket() {
    return bucket;
  }

  @DynamoDbAttribute("key")
  public String getKey() {
    return key;
  }

  @DynamoDbAttribute("contentType")
  public String getContentType() {
    return contentType;
  }

  @DynamoDbAttribute("size")
  public Long getSize() {
    return size;
  }

  @DynamoDbAttribute("primary")
  public boolean isPrimary() {
    return primary;
  }

  @DynamoDbAttribute("status")
  public MemeEmojiImageRefStatus getStatus() {
    return status;
  }

  @DynamoDbAttribute("rejectReason")
  public String getRejectReason() {
    return rejectReason;
  }

  @DynamoDbAttribute("createdAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  public Instant getCreatedAt() {
    return createdAt;
  }

  @DynamoDbAttribute("updatedAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  public Instant getUpdatedAt() {
    return updatedAt;
  }

  public static Builder builder() {
    return new Builder();
  }

  public static final class Builder {

    private String fileId;
    private String bucket;
    private String key;
    private String contentType;
    private Long size;
    private boolean primary;
    private MemeEmojiImageRefStatus status = MemeEmojiImageRefStatus.PENDING;
    private String rejectReason;
    private Instant createdAt;
    private Instant updatedAt;

    public Builder() {
    }

    public Builder fileId(String value) {
      this.fileId = value;
      return this;
    }

    public Builder bucket(String value) {
      this.bucket = value;
      return this;
    }

    public Builder key(String value) {
      this.key = value;
      return this;
    }

    public Builder contentType(String value) {
      this.contentType = value;
      return this;
    }

    public Builder size(Long value) {
      this.size = value;
      return this;
    }

    public Builder primary(boolean value) {
      this.primary = value;
      return this;
    }

    public Builder status(MemeEmojiImageRefStatus value) {
      this.status = value == null ? MemeEmojiImageRefStatus.PENDING : value;
      return this;
    }

    public Builder rejectReason(String value) {
      this.rejectReason = value;
      return this;
    }

    public Builder createdAt(Instant value) {
      this.createdAt = value;
      return this;
    }

    public Builder updatedAt(Instant value) {
      this.updatedAt = value;
      return this;
    }

    public MemeEmojiImageRefDdbEntity build() {
      return new MemeEmojiImageRefDdbEntity(
          fileId,
          bucket,
          key,
          contentType,
          size,
          primary,
          status,
          rejectReason,
          createdAt,
          updatedAt
      );
    }
  }
}