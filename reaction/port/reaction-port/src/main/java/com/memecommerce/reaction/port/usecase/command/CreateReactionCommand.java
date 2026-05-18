package com.memecommerce.reaction.port.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.reaction.domain.entity.ReactionEmojiType;
import com.memecommerce.reaction.domain.entity.ReactionTargetType;
import lombok.Builder;
import lombok.Getter;

@Getter
public class CreateReactionCommand {
  private final ReactionTargetType targetType;
  private final String targetId;
  private final ReactionEmojiType type;
  private final String reactionEmojiId;
  private final String sub;

  @Builder
  private CreateReactionCommand(
      ReactionTargetType targetType,
      String targetId,
      ReactionEmojiType type,
      String reactionEmojiId,
      String sub) {
    this.targetType = ValidationAssert.requireNonNull("targetType", targetType);
    this.targetId = ValidationAssert.requireNonBlank("targetId", targetId);
    this.type = ValidationAssert.requireNonNull("type", type);
    this.reactionEmojiId =
        ValidationAssert.requireNonBlank("reactionEmojiId", reactionEmojiId);
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
  }

  public static CreateReactionCommand of(
      ReactionTargetType targetType,
      String targetId,
      ReactionEmojiType type,
      String reactionEmojiId,
      String sub) {
    return CreateReactionCommand.builder()
        .targetType(targetType)
        .targetId(targetId)
        .type(type)
        .reactionEmojiId(reactionEmojiId)
        .sub(sub)
        .build();
  }
}
