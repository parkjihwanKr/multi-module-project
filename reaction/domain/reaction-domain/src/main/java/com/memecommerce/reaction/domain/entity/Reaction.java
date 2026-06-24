package com.memecommerce.reaction.domain.entity;

import java.time.Instant;

public final class Reaction {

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

  public String getId() {
    return id;
  }

  public String getTargetId() {
    return targetId;
  }

  public ReactionTargetType getTargetType() {
    return targetType;
  }

  public String getTargetKey() {
    return targetKey;
  }

  public String getReactionKey() {
    return reactionKey;
  }

  public String getUserSub() {
    return userSub;
  }

  public ReactionEmojiType getEmojiType() {
    return emojiType;
  }

  public String getReactionEmojiId() {
    return reactionEmojiId;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }

  public Instant getUpdatedAt() {
    return updatedAt;
  }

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
    if (targetType == null || targetId == null || targetId.isBlank()) {
      return null;
    }

    return targetType.getCode() + "#" + targetId;
  }

  public static String buildReactionKey(
      ReactionTargetType targetType,
      String targetId,
      String userSub,
      ReactionEmojiType emojiType,
      String reactionEmojiId) {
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