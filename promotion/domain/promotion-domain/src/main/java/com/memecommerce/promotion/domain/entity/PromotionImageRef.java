package com.memecommerce.promotion.domain.entity;

import java.time.Instant;

public final class PromotionImageRef {

  private final String fileId;
  private final String bucket;
  private final String key;
  private final String contentType;
  private final Long size;
  private final boolean primary;
  private final PromotionImageRefStatus status;
  private final String rejectReason;
  private final Instant createdAt;
  private final Instant updatedAt;

  private PromotionImageRef(
      String fileId,
      String bucket,
      String key,
      String contentType,
      Long size,
      boolean primary,
      PromotionImageRefStatus status,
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
    this.status = status == null ? PromotionImageRefStatus.PENDING : status;
    this.rejectReason = rejectReason;
    this.createdAt = createdAt;
    this.updatedAt = updatedAt;
  }

  public static PromotionImageRef of(
      String fileId,
      String bucket,
      String key,
      String contentType,
      Long size,
      boolean primary,
      PromotionImageRefStatus status,
      String rejectReason,
      Instant createdAt,
      Instant updatedAt
  ) {
    return builder()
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

  public String getFileId() { return fileId; }
  public String getBucket() { return bucket; }
  public String getKey() { return key; }
  public String getContentType() { return contentType; }
  public Long getSize() { return size; }
  public boolean isPrimary() { return primary; }
  public PromotionImageRefStatus getStatus() { return status; }
  public String getRejectReason() { return rejectReason; }
  public Instant getCreatedAt() { return createdAt; }
  public Instant getUpdatedAt() { return updatedAt; }

  public Builder toBuilder() {
    return builder()
        .fileId(fileId)
        .bucket(bucket)
        .key(key)
        .contentType(contentType)
        .size(size)
        .primary(primary)
        .status(status)
        .rejectReason(rejectReason)
        .createdAt(createdAt)
        .updatedAt(updatedAt);
  }

  public static Builder builder() { return new Builder(); }

  public static final class Builder {
    private String fileId;
    private String bucket;
    private String key;
    private String contentType;
    private Long size;
    private boolean primary;
    private PromotionImageRefStatus status = PromotionImageRefStatus.PENDING;
    private String rejectReason;
    private Instant createdAt;
    private Instant updatedAt;

    private Builder() {}

    public Builder fileId(String value) { this.fileId = value; return this; }
    public Builder bucket(String value) { this.bucket = value; return this; }
    public Builder key(String value) { this.key = value; return this; }
    public Builder contentType(String value) { this.contentType = value; return this; }
    public Builder size(Long value) { this.size = value; return this; }
    public Builder primary(boolean value) { this.primary = value; return this; }
    public Builder status(PromotionImageRefStatus value) {
      this.status = value == null ? PromotionImageRefStatus.PENDING : value;
      return this;
    }
    public Builder rejectReason(String value) { this.rejectReason = value; return this; }
    public Builder createdAt(Instant value) { this.createdAt = value; return this; }
    public Builder updatedAt(Instant value) { this.updatedAt = value; return this; }

    public PromotionImageRef build() {
      return new PromotionImageRef(
          fileId, bucket, key, contentType, size, primary, status, rejectReason, createdAt, updatedAt);
    }
  }
}
