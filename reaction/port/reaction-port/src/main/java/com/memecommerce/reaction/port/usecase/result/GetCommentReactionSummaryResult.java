package com.memecommerce.reaction.port.usecase.result;

import lombok.Builder;
import lombok.Getter;

@Getter
public class GetCommentReactionSummaryResult {
  private final String id;
  private final String targetId;
  private final String reactionEmojiId;
  private final int reactionCount;
  private final String createdAt;
  private final String updatedAt;

  @Builder
  private GetCommentReactionSummaryResult(
      String id, String targetId, String reactionEmojiId,
      int reactionCount, String createdAt, String updatedAt) {
    this.id = id;
    this.targetId = targetId;
    this.reactionEmojiId = reactionEmojiId;
    this.reactionCount = reactionCount;
    this.createdAt = createdAt;
    this.updatedAt = updatedAt;
  }
}
