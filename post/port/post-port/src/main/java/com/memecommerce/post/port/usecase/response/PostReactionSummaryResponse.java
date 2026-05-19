package com.memecommerce.post.port.usecase.response;

import lombok.Builder;
import lombok.Getter;

@Getter
public class PostReactionSummaryResponse {
  private final String emojiType;
  private final String reactionEmojiId;
  private final String name;
  private final String imageKey;
  private final long count;

  @Builder
  private PostReactionSummaryResponse(
      String emojiType, String reactionEmojiId, String name, String imageKey, long count) {
    this.emojiType = emojiType;
    this.reactionEmojiId = reactionEmojiId;
    this.name = name;
    this.imageKey = imageKey;
    this.count = count;
  }
}
