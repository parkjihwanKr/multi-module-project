package com.memecommerce.file.domain.entity;

import java.time.Instant;

public final class UploadFile {

  private final String userSub;
  private final String fileId;
  private final String pubId;
  private final FileType fileType;
  private final String bucket;
  private final String key;
  private final String contentType;
  private final Long size;
  private final Instant createdAt;
  private final String nickname;
  private final String productId;

  private UploadFile(
      String userSub,
      String fileId,
      String pubId,
      FileType fileType,
      String bucket,
      String key,
      String contentType,
      Long size,
      Instant createdAt,
      String nickname,
      String productId
  ) {
    this.userSub = userSub;
    this.fileId = fileId;
    this.pubId = pubId;
    this.fileType = fileType;
    this.bucket = bucket;
    this.key = key;
    this.contentType = contentType;
    this.size = size;
    this.createdAt = createdAt;
    this.nickname = nickname;
    this.productId = productId;
  }

  public String getUserSub() {
    return userSub;
  }

  public String getFileId() {
    return fileId;
  }

  public String getPubId() {
    return pubId;
  }

  public FileType getFileType() {
    return fileType;
  }

  public String getBucket() {
    return bucket;
  }

  public String getKey() {
    return key;
  }

  public String getContentType() {
    return contentType;
  }

  public Long getSize() {
    return size;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }

  public String getNickname() {
    return nickname;
  }

  public String getProductId() {
    return productId;
  }

  public static Builder builder() {
    return new Builder();
  }

  public Builder toBuilder() {
    return builder()
        .userSub(userSub)
        .fileId(fileId)
        .pubId(pubId)
        .fileType(fileType)
        .bucket(bucket)
        .key(key)
        .contentType(contentType)
        .size(size)
        .createdAt(createdAt)
        .nickname(nickname)
        .productId(productId);
  }

  public static final class Builder {

    private String userSub;
    private String fileId;
    private String pubId;
    private FileType fileType;
    private String bucket;
    private String key;
    private String contentType;
    private Long size;
    private Instant createdAt;
    private String nickname;
    private String productId;

    private Builder() {
    }

    public Builder userSub(String value) {
      this.userSub = value;
      return this;
    }

    public Builder fileId(String value) {
      this.fileId = value;
      return this;
    }

    public Builder pubId(String value) {
      this.pubId = value;
      return this;
    }

    public Builder fileType(FileType value) {
      this.fileType = value;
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

    public Builder createdAt(Instant value) {
      this.createdAt = value;
      return this;
    }

    public Builder nickname(String value) {
      this.nickname = value;
      return this;
    }

    public Builder productId(String value) {
      this.productId = value;
      return this;
    }

    public UploadFile build() {
      return new UploadFile(
          userSub,
          fileId,
          pubId,
          fileType,
          bucket,
          key,
          contentType,
          size,
          createdAt,
          nickname,
          productId
      );
    }
  }
}