package com.memecommerce.file.infra.ddb.entity;

import com.memecommerce.file.domain.entity.FileType;
import com.memecommerce.file.domain.entity.UploadFile;
import com.memecommerce.file.infra.ddb.converter.FileTypeConverter;
import com.memecommerce.platform.aws.ddb.converter.InstantEpochMillisConverter;
import java.time.Instant;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbConvertedBy;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbImmutable;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSecondaryPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSecondarySortKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSortKey;

@DynamoDbImmutable(builder = UploadFileDdbEntity.Builder.class)
public final class UploadFileDdbEntity {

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
  private final String productId;

  private UploadFileDdbEntity(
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

  public static UploadFileDdbEntity from(UploadFile domain) {
    return builder()
        .userSub(domain.getUserSub())
        .fileId(domain.getFileId())
        .pubId(domain.getPubId())
        .fileType(domain.getFileType())
        .bucket(domain.getBucket())
        .key(domain.getKey())
        .contentType(domain.getContentType())
        .size(domain.getSize())
        .createdAt(domain.getCreatedAt())
        .nickname(domain.getNickname())
        .productId(domain.getProductId())
        .build();
  }

  public UploadFile toDomain() {
    return UploadFile.builder()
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
        .productId(productId)
        .build();
  }

  @DynamoDbPartitionKey
  @DynamoDbAttribute("userSub")
  public String getUserSub() {
    return userSub;
  }

  @DynamoDbSortKey
  @DynamoDbAttribute("fileId")
  public String getFileId() {
    return fileId;
  }

  @DynamoDbSecondaryPartitionKey(indexNames = PUB_ID_CREATED_AT_INDEX)
  @DynamoDbAttribute("pubId")
  public String getPubId() {
    return pubId;
  }

  @DynamoDbAttribute("fileType")
  @DynamoDbConvertedBy(FileTypeConverter.class)
  public FileType getFileType() {
    return fileType;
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

  @DynamoDbSecondarySortKey(indexNames = PUB_ID_CREATED_AT_INDEX)
  @DynamoDbAttribute("createdAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  public Instant getCreatedAt() {
    return createdAt;
  }

  @DynamoDbAttribute("nickname")
  public String getNickname() {
    return nickname;
  }

  @DynamoDbAttribute("productId")
  public String getProductId() {
    return productId;
  }

  public static Builder builder() {
    return new Builder();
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

    public Builder() {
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

    public UploadFileDdbEntity build() {
      return new UploadFileDdbEntity(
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