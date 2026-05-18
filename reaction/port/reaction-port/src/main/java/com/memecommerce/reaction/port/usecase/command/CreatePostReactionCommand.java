package com.memecommerce.reaction.port.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.reaction.domain.entity.ReactionEmojiType;
import lombok.Builder;
import lombok.Getter;

@Getter
public class CreatePostReactionCommand {
  private final String postId;    // postId
  private final ReactionEmojiType type;
  private final String reactionEmojiId;
  private final String sub;

  @Builder
  private CreatePostReactionCommand(
      String postId, ReactionEmojiType type, String reactionEmojiId, String sub) {
    this.postId = ValidationAssert.requireNonBlank("postId", postId);
    this.type = ValidationAssert.requireNonNull("type", type);
    this.reactionEmojiId 
        = ValidationAssert.requireNonBlank("reactionEmojiId", reactionEmojiId);
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
  }

  public static CreatePostReactionCommand of(
      String postId, ReactionEmojiType type, String reactionEmojiId, String sub) {
    return CreatePostReactionCommand.builder()
        .postId(postId)
        .type(type)
        .reactionEmojiId(reactionEmojiId)
        .sub(sub)
        .build();
  }
}
