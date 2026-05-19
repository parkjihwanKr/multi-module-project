package com.memecommerce.reaction.port.usecase.result;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class GetPostReactionSummaryResult {
  private final String emojiType;
  private final String reactionEmojiId;
  private final long count;

  @Builder
  private GetPostReactionSummaryResult(
      String emojiType, String reactionEmojiId, long count) {
    this.emojiType = ValidationAssert.requireNonBlank("emojiType", emojiType);
    this.reactionEmojiId
        = ValidationAssert.requireNonBlank("reactionEmojiId", reactionEmojiId);
    this.count = count;
  }
}