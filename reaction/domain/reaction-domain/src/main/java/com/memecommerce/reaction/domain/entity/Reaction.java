package com.memecommerce.reaction.domain.entity;

import com.memecommerce.common.entity.InstantEpochMillisConverter;
import java.time.Instant;
import software.amazon.awssdk.enhanced.dynamodb.extensions.annotations.DynamoDbVersionAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbConvertedBy;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbImmutable;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSecondaryPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSecondarySortKey;

@DynamoDbImmutable(builder = Reaction.Builder.class)
public final class Reaction {
  public static final String TARGET_CREATED_AT_INDEX = "TargetCreatedAtIndex";
  public static final String USER_SUB_CREATED_AT_INDEX = "UserSubCreatedAtIndex";
  public static final String TARGET_USER_SUB_INDEX = "TargetUserSubIndex";

  private final String id;
  private final String targetId;
  private final String targetType;
  private final String targetKey;
  private final String userSub;
  private final String memeEmojiId;
  private final Instant createdAt;
  private final Instant updatedAt;
  private final Long ver;

  public Reaction(
      String id,
      String targetId,
      String targetType,
      String targetKey,
      String userSub,
      String memeEmojiId,
      Instant createdAt,
      Instant updatedAt,
      Long ver) {
    this.id = id;
    this.targetId = targetId;
    this.targetType = targetType;
    this.targetKey = targetKey == null ? buildTargetKey(targetType, targetId) : targetKey;
    this.userSub = userSub;
    this.memeEmojiId = memeEmojiId;
    this.createdAt = createdAt;
    this.updatedAt = updatedAt;
    this.ver = ver;
  }

  @DynamoDbPartitionKey
  @DynamoDbAttribute("id")
  public String getId() {
    return id;
  }

  @DynamoDbAttribute("targetId")
  public String getTargetId() {
    return targetId;
  }

  @DynamoDbAttribute("targetType")
  public String getTargetType() {
    return targetType;
  }

  @DynamoDbAttribute("targetKey")
  @DynamoDbSecondaryPartitionKey(indexNames = {
      TARGET_CREATED_AT_INDEX,
      TARGET_USER_SUB_INDEX
  })
  public String getTargetKey() {
    return targetKey;
  }

  @DynamoDbAttribute("userSub")
  @DynamoDbSecondaryPartitionKey(indexNames = USER_SUB_CREATED_AT_INDEX)
  @DynamoDbSecondarySortKey(indexNames = TARGET_USER_SUB_INDEX)
  public String getUserSub() {
    return userSub;
  }

  @DynamoDbAttribute("memeEmojiId")
  public String getMemeEmojiId() {
    return memeEmojiId;
  }

  @DynamoDbAttribute("createdAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  @DynamoDbSecondarySortKey(indexNames = {
      TARGET_CREATED_AT_INDEX,
      USER_SUB_CREATED_AT_INDEX
  })
  public Instant getCreatedAt() {
    return createdAt;
  }

  @DynamoDbAttribute("updatedAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  public Instant getUpdatedAt() {
    return updatedAt;
  }

  @DynamoDbVersionAttribute
  public Long getVer() {
    return ver;
  }

  public Builder toBuilder() {
    return Builder.builder()
        .id(id)
        .targetId(targetId)
        .targetType(targetType)
        .targetKey(targetKey)
        .userSub(userSub)
        .memeEmojiId(memeEmojiId)
        .createdAt(createdAt)
        .updatedAt(updatedAt)
        .ver(ver);
  }

  public static String buildTargetKey(String targetType, String targetId) {
    if (targetType == null || targetType.isBlank() || targetId == null || targetId.isBlank()) {
      return null;
    }
    return targetType + "#" + targetId;
  }

  public static final class Builder {
    private String id;
    private String targetId;
    private String targetType;
    private String targetKey;
    private String userSub;
    private String memeEmojiId;
    private Instant createdAt;
    private Instant updatedAt;
    private Long ver;

    public Builder() {}

    public static Builder builder() {
      return new Builder();
    }

    public Builder id(String v) { this.id = v; return this; }
    public Builder targetId(String v) { this.targetId = v; return this; }
    public Builder targetType(String v) { this.targetType = v; return this; }
    public Builder targetKey(String v) { this.targetKey = v; return this; }
    public Builder userSub(String v) { this.userSub = v; return this; }
    public Builder memeEmojiId(String v) { this.memeEmojiId = v; return this; }
    public Builder createdAt(Instant v) { this.createdAt = v; return this; }
    public Builder updatedAt(Instant v) { this.updatedAt = v; return this; }
    public Builder ver(Long v) { this.ver = v; return this; }

    public Reaction build() {
      return new Reaction(
          id,
          targetId,
          targetType,
          targetKey,
          userSub,
          memeEmojiId,
          createdAt,
          updatedAt,
          ver);
    }
  }
}
