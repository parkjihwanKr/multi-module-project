package com.memecommerce.emoji.infra.ddb.entity;

import com.memecommerce.emoji.domain.entity.EmojiImageRef;
import com.memecommerce.emoji.domain.entity.EmojiImageStatus;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbImmutable;

@DynamoDbImmutable(builder = EmojiImageRefDdbEntity.Builder.class)
public final class EmojiImageRefDdbEntity {

  private final String id;
  private final String fileId;
  private final String fileKey;
  private final String originalFilename;
  private final String mimeType;
  private final Long size;
  private final Boolean primary;
  private final EmojiImageStatus status;
  private final String rejectReason;

  private EmojiImageRefDdbEntity(
      String id,
      String fileId,
      String fileKey,
      String originalFilename,
      String mimeType,
      Long size,
      Boolean primary,
      EmojiImageStatus status,
      String rejectReason
  ) {
    this.id = id;
    this.fileId = fileId;
    this.fileKey = fileKey;
    this.originalFilename = originalFilename;
    this.mimeType = mimeType;
    this.size = size;
    this.primary = Boolean.TRUE.equals(primary);
    this.status = status == null ? EmojiImageStatus.PENDING : status;
    this.rejectReason = rejectReason;
  }

  public EmojiImageRef toDomain() {
    return EmojiImageRef.builder()
        .id(id)
        .fileId(fileId)
        .fileKey(fileKey)
        .originalFilename(originalFilename)
        .mimeType(mimeType)
        .size(size)
        .primary(primary)
        .status(status)
        .rejectReason(rejectReason)
        .build();
  }

  @DynamoDbAttribute("id")
  public String getId() {
    return id;
  }

  @DynamoDbAttribute("fileId")
  public String getFileId() {
    return fileId;
  }

  @DynamoDbAttribute("fileKey")
  public String getFileKey() {
    return fileKey;
  }

  @DynamoDbAttribute("originalFilename")
  public String getOriginalFilename() {
    return originalFilename;
  }

  @DynamoDbAttribute("mimeType")
  public String getMimeType() {
    return mimeType;
  }

  @DynamoDbAttribute("size")
  public Long getSize() {
    return size;
  }

  @DynamoDbAttribute("primary")
  public Boolean isPrimary() {
    return primary;
  }

  @DynamoDbAttribute("status")
  public EmojiImageStatus getStatus() {
    return status;
  }

  @DynamoDbAttribute("rejectReason")
  public String getRejectReason() {
    return rejectReason;
  }

  public static Builder builder() {
    return new Builder();
  }

  public static final class Builder {

    private String id;
    private String fileId;
    private String fileKey;
    private String originalFilename;
    private String mimeType;
    private Long size;
    private Boolean primary;
    private EmojiImageStatus status;
    private String rejectReason;

    public Builder() {
    }

    public Builder id(String value) {
      this.id = value;
      return this;
    }

    public Builder fileId(String value) {
      this.fileId = value;
      return this;
    }

    public Builder fileKey(String value) {
      this.fileKey = value;
      return this;
    }

    public Builder originalFilename(String value) {
      this.originalFilename = value;
      return this;
    }

    public Builder mimeType(String value) {
      this.mimeType = value;
      return this;
    }

    public Builder size(Long value) {
      this.size = value;
      return this;
    }

    public Builder primary(Boolean value) {
      this.primary = value;
      return this;
    }

    public Builder status(EmojiImageStatus value) {
      this.status = value;
      return this;
    }

    public Builder rejectReason(String value) {
      this.rejectReason = value;
      return this;
    }

    public EmojiImageRefDdbEntity build() {
      return new EmojiImageRefDdbEntity(
          id,
          fileId,
          fileKey,
          originalFilename,
          mimeType,
          size,
          primary,
          status,
          rejectReason
      );
    }
  }
}