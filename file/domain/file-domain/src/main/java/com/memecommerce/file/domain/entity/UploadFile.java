package com.memecommerce.file.domain.entity;

import lombok.Builder;
import lombok.Getter;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbBean;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbImmutable;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSortKey;

@Getter
@Builder(toBuilder = true)
@DynamoDbBean
@DynamoDbImmutable(builder = UploadFile.UploadFileBuilder.class)
public class UploadFile {
  private String userSub;     // PK
  private String fileId;      // SK: e.g. "role-doc#2025-10-22#uuid"
  private String fileType;    // e.g. "role-doc"
  private String bucket;      // "meme-commerce-bucket"
  private String key;         // "users/{nickname}/roles/credentials/..."
  private String contentType; // "application/pdf"
  private Long   size;        // bytes
  private Long   createdAt;   // epoch millis
  private String nickname;    // GSI 관련 활용 가능성 존재하여 추가
  private Boolean isDeleted;  // soft delete, S3 lifecycle 처리
  private Long deletedAt;     // epoct millis

  @DynamoDbPartitionKey
  @DynamoDbAttribute("userSub")
  public String getUserSub() { return userSub; }

  @DynamoDbSortKey
  @DynamoDbAttribute("fileId")
  public String getFileId() { return fileId; }

  @DynamoDbAttribute("fileType")
  public String getFileType() { return fileType; }

  @DynamoDbAttribute("bucket")
  public String getBucket() { return bucket; }

  @DynamoDbAttribute("key")
  public String getKey() { return key; }

  @DynamoDbAttribute("contentType")
  public String getContentType() { return contentType; }

  @DynamoDbAttribute("size")
  public Long getSize() { return size; }

  @DynamoDbAttribute("createdAt")
  public Long getCreatedAt() { return createdAt; }

  @DynamoDbAttribute("isDeleted")
  public Boolean getIsDeleted() { return isDeleted; }

  @DynamoDbAttribute("deletedAt")
  public Long getDeletedAt() { return deletedAt; }

  public UploadFile of(
      String sub, String fileId, String key,
      Long now, String ownerNickname){
    return UploadFile.builder()
        .userSub(sub)
        .fileId(fileId)
        .key(key)
        .createdAt(now)
        .nickname(ownerNickname)
        .build();
  }
}
