package com.memecommerce.file.domain.entity;

import com.memecommerce.common.entity.InstantEpochMillisConverter;
import java.time.Instant;
import lombok.AllArgsConstructor;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbConvertedBy;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbImmutable;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSecondaryPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSecondarySortKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSortKey;

@AllArgsConstructor
@DynamoDbImmutable(builder = UploadFile.Builder.class)
public final class UploadFile {
  public static final String PUB_ID_CREATED_AT_INDEX = "PubIdCreatedAtIndex";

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
  private final Boolean isDeleted;
  private final String productId;
  private final Instant deletedAt;

  @DynamoDbPartitionKey
  @DynamoDbAttribute("userSub")
  public String getUserSub() { return userSub; }

  @DynamoDbSortKey
  @DynamoDbAttribute("fileId")
  public String getFileId() { return fileId; }

  @DynamoDbAttribute("pubId")
  @DynamoDbSecondaryPartitionKey(indexNames = PUB_ID_CREATED_AT_INDEX)
  public String getPubId() { return pubId; }

  @DynamoDbAttribute("fileType")
  @DynamoDbConvertedBy(FileTypeConverter.class)
  public FileType getFileType() { return fileType; }

  @DynamoDbAttribute("bucket")
  public String getBucket() { return bucket; }

  @DynamoDbAttribute("key")
  public String getKey() { return key; }

  @DynamoDbAttribute("contentType")
  public String getContentType() { return contentType; }

  @DynamoDbAttribute("size")
  public Long getSize() { return size; }

  @DynamoDbAttribute("createdAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  @DynamoDbSecondarySortKey(indexNames = PUB_ID_CREATED_AT_INDEX)
  public Instant getCreatedAt() { return createdAt; }

  @DynamoDbAttribute("nickname")
  public String getNickname() { return nickname; }

  @DynamoDbAttribute("isDeleted")
  public Boolean getIsDeleted() { return isDeleted; }

  @DynamoDbAttribute("productId")
  public String getProductId() { return productId; }

  @DynamoDbAttribute("deletedAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  public Instant getDeletedAt() { return deletedAt; }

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
    private Boolean isDeleted;
    private String productId;
    private Instant deletedAt;

    public Builder() {}

    public static Builder builder() { return new Builder(); }

    public Builder userSub(String v) { this.userSub = v; return this; }
    public Builder fileId(String v) { this.fileId = v; return this; }
    public Builder pubId(String v) { this.pubId = v; return this; }

    public Builder fileType(FileType v) { this.fileType = v; return this; }
    public Builder bucket(String v) { this.bucket = v; return this; }
    public Builder key(String v) { this.key = v; return this; }
    public Builder contentType(String v) { this.contentType = v; return this; }
    public Builder size(Long v) { this.size = v; return this; }
    public Builder createdAt(Instant v) { this.createdAt = v; return this; }

    public Builder nickname(String v) { this.nickname = v; return this; }
    public Builder isDeleted(Boolean v) { this.isDeleted = v; return this; }
    public Builder productId(String v) { this.productId = v; return this; }
    public Builder deletedAt(Instant v) { this.deletedAt = v; return this; }

    public UploadFile build() {
      return new UploadFile(
          userSub, fileId, pubId,
          fileType, bucket, key, contentType, size, createdAt,
          nickname, isDeleted, productId, deletedAt
      );
    }
  }

  public Builder toBuilder() {
    return Builder.builder()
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
        .isDeleted(isDeleted)
        .productId(productId)
        .deletedAt(deletedAt);
  }
}
