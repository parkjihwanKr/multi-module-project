package com.memecommerce.emoji.domain.entity;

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

  private EmojiImageRef(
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

  public String getId() {
    return id;
  }

  public String getFileId() {
    return fileId;
  }

  public String getFileKey() {
    return fileKey;
  }

  public String getOriginalFilename() {
    return originalFilename;
  }

  public String getMimeType() {
    return mimeType;
  }

  public Long getSize() {
    return size;
  }

  public Boolean isPrimary() {
    return primary;
  }

  public EmojiImageStatus getStatus() {
    return status;
  }

  public String getRejectReason() {
    return rejectReason;
  }

  public static Builder builder() {
    return new Builder();
  }

  public Builder toBuilder() {
    return builder()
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

    private Builder() {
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

    public EmojiImageRef build() {
      return new EmojiImageRef(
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