package com.memecommerce.reaction.port.usecase.request;

import com.memecommerce.reaction.domain.entity.ReactionEmojiType;
import com.memecommerce.reaction.domain.entity.ReactionTargetType;
import lombok.Builder;
import lombok.Getter;

@Getter
public class CreateReactionRequest {

  private final String sub;
  private final String targetId;
  private final ReactionTargetType targetType;
  private final ReactionEmojiType emojiType;
  private final String reactionEmojiId;
  private final String entitlementId;

  @Builder
  private CreateReactionRequest(
      String sub, String targetId, ReactionTargetType targetType,
      ReactionEmojiType emojiType, String reactionEmojiId, String entitlementId) {
    this.entitlementId = entitlementId;
    this.sub = sub;
    this.targetId = targetId;
    this.targetType = targetType;
    this.emojiType = emojiType;
    this.reactionEmojiId = reactionEmojiId;
  }

  public static CreateReactionRequest of(
      String sub, String targetId, ReactionTargetType targetType,
      ReactionEmojiType emojiType, String reactionEmojiId) {
    return CreateReactionRequest.builder()
        .sub(sub)
        .targetId(targetId)
        .targetType(targetType)
        .emojiType(emojiType)
        .reactionEmojiId(reactionEmojiId)
        .build();
  }
}
