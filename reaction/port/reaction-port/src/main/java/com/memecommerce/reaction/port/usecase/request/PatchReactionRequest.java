package com.memecommerce.reaction.port.usecase.request;

import com.memecommerce.reaction.domain.entity.ReactionEmojiType;
import com.memecommerce.reaction.domain.entity.ReactionTargetType;
import lombok.Builder;
import lombok.Getter;

@Getter
public class PatchReactionRequest {

  private final String id;
  private final String sub;
  private final String targetId;
  private final ReactionTargetType targetType;
  private final ReactionEmojiType emojiType;
  private final String reactionEmojiId;              // memeEmojiId or emojiId

  @Builder
  public PatchReactionRequest(
      String id, String sub, String targetId,
      ReactionTargetType targetType, ReactionEmojiType emojiType, String reactionEmojiId) {
    this.id = id;
    this.sub = sub;
    this.targetId = targetId;
    this.targetType = targetType;
    this.emojiType = emojiType;
    this.reactionEmojiId = reactionEmojiId;
  }

  public static PatchReactionRequest of(
      String id, String sub, String targetId,
      ReactionTargetType targetType, ReactionEmojiType emojiType, String reactionEmojiId) {
    return PatchReactionRequest.builder()
        .id(id)
        .sub(sub)
        .targetId(targetId)
        .targetType(targetType)
        .emojiType(emojiType)
        .reactionEmojiId(reactionEmojiId)
        .build();
  }
}
