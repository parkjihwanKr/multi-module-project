package com.memecommerce.reaction.port.usecase.response;

import com.memecommerce.reaction.domain.entity.Reaction;
import java.time.Instant;
import lombok.Builder;
import lombok.Getter;

@Getter
public class CreateReactionResponse {
  private final String id;
  private final String targetId;
  private final String targetType;
  private final String targetKey;
  private final String reactionKey;
  private final String userSub;
  private final String emojiType;
  private final String reactionEmojiId;
  private final Instant createdAt;
  private final Instant updatedAt;

  @Builder
  private CreateReactionResponse(
      String id,
      String targetId,
      String targetType,
      String targetKey,
      String reactionKey,
      String userSub,
      String emojiType,
      String reactionEmojiId,
      Instant createdAt,
      Instant updatedAt) {
    this.id = id;
    this.targetId = targetId;
    this.targetType = targetType;
    this.targetKey = targetKey;
    this.reactionKey = reactionKey;
    this.userSub = userSub;
    this.emojiType = emojiType;
    this.reactionEmojiId = reactionEmojiId;
    this.createdAt = createdAt;
    this.updatedAt = updatedAt;
  }

  public static CreateReactionResponse from(Reaction reaction) {
    return CreateReactionResponse.builder()
        .id(reaction.getId())
        .targetId(reaction.getTargetId())
        .targetType(reaction.getTargetType() == null ? null : reaction.getTargetType().getCode())
        .targetKey(reaction.getTargetKey())
        .reactionKey(reaction.getReactionKey())
        .userSub(reaction.getUserSub())
        .emojiType(reaction.getEmojiType() == null ? null : reaction.getEmojiType().getCode())
        .reactionEmojiId(reaction.getReactionEmojiId())
        .createdAt(reaction.getCreatedAt())
        .updatedAt(reaction.getUpdatedAt())
        .build();
  }
}
