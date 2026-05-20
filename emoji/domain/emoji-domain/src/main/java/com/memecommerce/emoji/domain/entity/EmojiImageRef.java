package com.memecommerce.emoji.domain.entity;

import lombok.AllArgsConstructor;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbImmutable;

@AllArgsConstructor
@DynamoDbImmutable(builder = EmojiImageRef.Builder.class)
public final class EmojiImageRef {
  private final String id;
  private final String fileId;
  private final String fileKey;
  private final String originalFilename;
  private final String mimeType;
  private final Long size;
  private final Boolean primary;
  private final EmojiImageStatus status;
  private final String rejectReason;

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

    public Builder() {}

    public Builder id(String v) {
      this.id = v;
      return this;
    }

    public Builder fileId(String v) {
      this.fileId = v;
      return this;
    }

    public Builder fileKey(String v) {
      this.fileKey = v;
      return this;
    }

    public Builder originalFilename(String v) {
      this.originalFilename = v;
      return this;
    }

    public Builder mimeType(String v) {
      this.mimeType = v;
      return this;
    }

    public Builder size(Long v) {
      this.size = v;
      return this;
    }

    public Builder primary(Boolean v) {
      this.primary = v;
      return this;
    }

    public Builder status(EmojiImageStatus v) {
      this.status = v;
      return this;
    }

    public Builder rejectReason(String v) {
      this.rejectReason = v;
      return this;
    }

    public static Builder builder() {
      return new Builder();
    }

    public EmojiImageRef build() {
      return new EmojiImageRef(
          id,
          fileId,
          fileKey,
          originalFilename,
          mimeType,
          size,
          Boolean.TRUE.equals(primary),
          status == null ? EmojiImageStatus.PENDING : status,
          rejectReason
      );
    }
  }

  public Builder toBuilder() {
    return Builder.builder()
        .id(id)
        .fileId(fileId)
        .fileKey(fileKey)
        .originalFilename(originalFilename)
        .mimeType(mimeType)
        .size(size)
        .primary(primary)
        .status(status)
        .rejectReason(rejectReason);
  }
}
