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
  public static final String REACTION_KEY_INDEX = "ReactionKeyIndex";

  private final String id;
  private final String targetId;
  private final ReactionTargetType targetType;
  private final String targetKey;
  private final String reactionKey;
  private final String userSub;
  private final ReactionEmojiType emojiType;
  private final String reactionEmojiId;
  private final Instant createdAt;
  private final Instant updatedAt;
  private final Long ver;

  public Reaction(
      String id,
      String targetId,
      ReactionTargetType targetType,
      String targetKey,
      String reactionKey,
      String userSub,
      ReactionEmojiType emojiType,
      String reactionEmojiId,
      Instant createdAt,
      Instant updatedAt,
      Long ver) {
    this.id = id;
    this.targetId = targetId;
    this.targetType = targetType;
    this.targetKey = targetKey == null ? buildTargetKey(targetType, targetId) : targetKey;
    this.reactionKey = reactionKey == null
        ? buildReactionKey(targetType, targetId, userSub, emojiType, reactionEmojiId)
        : reactionKey;
    this.userSub = userSub;
    this.emojiType = emojiType;
    this.reactionEmojiId = reactionEmojiId;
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
  @DynamoDbConvertedBy(ReactionTargetTypeConverter.class)
  public ReactionTargetType getTargetType() {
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

  @DynamoDbAttribute("reactionKey")
  @DynamoDbSecondaryPartitionKey(indexNames = REACTION_KEY_INDEX)
  public String getReactionKey() {
    return reactionKey;
  }

  @DynamoDbAttribute("userSub")
  @DynamoDbSecondaryPartitionKey(indexNames = USER_SUB_CREATED_AT_INDEX)
  @DynamoDbSecondarySortKey(indexNames = TARGET_USER_SUB_INDEX)
  public String getUserSub() {
    return userSub;
  }

  @DynamoDbAttribute("emojiType")
  @DynamoDbConvertedBy(ReactionEmojiTypeConverter.class)
  public ReactionEmojiType getEmojiType() {
    return emojiType;
  }

  @DynamoDbAttribute("reactionEmojiId")
  public String getReactionEmojiId() {
    return reactionEmojiId;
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
        .reactionKey(reactionKey)
        .userSub(userSub)
        .emojiType(emojiType)
        .reactionEmojiId(reactionEmojiId)
        .createdAt(createdAt)
        .updatedAt(updatedAt)
        .ver(ver);
  }

  public static String buildTargetKey(ReactionTargetType targetType, String targetId) {
    // 1) targetKey 생성에 필요한 값 검증
    if (targetType == null || targetId == null || targetId.isBlank()) {
      return null;
    }

    // 2) targetType#targetId 형태의 조회 키 생성
    return targetType.getCode() + "#" + targetId;
  }

  public static String buildReactionKey(
      ReactionTargetType targetType,
      String targetId,
      String userSub,
      ReactionEmojiType emojiType,
      String reactionEmojiId) {
    // 1) reactionKey 생성에 필요한 값 검증
    if (targetType == null
        || targetId == null
        || targetId.isBlank()
        || userSub == null
        || userSub.isBlank()
        || emojiType == null
        || reactionEmojiId == null
        || reactionEmojiId.isBlank()) {
      return null;
    }

    // 2) target/user/emoji 기준 중복 리액션 방지 키 생성
    return targetType.getCode()
        + "#"
        + targetId
        + "#"
        + userSub
        + "#"
        + emojiType.getCode()
        + "#"
        + reactionEmojiId;
  }

  public static final class Builder {
    private String id;
    private String targetId;
    private ReactionTargetType targetType;
    private String targetKey;
    private String reactionKey;
    private String userSub;
    private ReactionEmojiType emojiType;
    private String reactionEmojiId;
    private Instant createdAt;
    private Instant updatedAt;
    private Long ver;

    public Builder() {}

    public static Builder builder() {
      return new Builder();
    }

    public Builder id(String v) {
      this.id = v;
      return this;
    }

    public Builder targetId(String v) {
      this.targetId = v;
      return this;
    }

    public Builder targetType(String v) {
      this.targetType = ReactionTargetType.from(v);
      return this;
    }

    public Builder targetType(ReactionTargetType v) {
      this.targetType = v;
      return this;
    }

    public Builder targetKey(String v) {
      this.targetKey = v;
      return this;
    }

    public Builder reactionKey(String v) {
      this.reactionKey = v;
      return this;
    }

    public Builder userSub(String v) {
      this.userSub = v;
      return this;
    }

    public Builder emojiType(String v) {
      this.emojiType = ReactionEmojiType.from(v);
      return this;
    }

    public Builder emojiType(ReactionEmojiType v) {
      this.emojiType = v;
      return this;
    }

    public Builder reactionEmojiId(String v) {
      this.reactionEmojiId = v;
      return this;
    }

    public Builder createdAt(Instant v) {
      this.createdAt = v;
      return this;
    }

    public Builder updatedAt(Instant v) {
      this.updatedAt = v;
      return this;
    }

    public Builder ver(Long v) {
      this.ver = v;
      return this;
    }

    public Reaction build() {
      return new Reaction(
          id,
          targetId,
          targetType,
          targetKey,
          reactionKey,
          userSub,
          emojiType,
          reactionEmojiId,
          createdAt,
          updatedAt,
          ver);
    }
  }
}