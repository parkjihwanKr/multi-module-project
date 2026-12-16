package com.memecommerce.reaction.port.usecase.result;

import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class ReactionSummaryResult {
  private final String targetKey;
  private final long reactionCount;
  private final List<EmojiCount> emojiCounts;

  @Builder
  private ReactionSummaryResult(
      String targetKey, long reactionCount, List<EmojiCount> emojiCounts) {
    this.targetKey = targetKey;
    this.reactionCount = reactionCount;
    this.emojiCounts = emojiCounts == null ? List.of() : List.copyOf(emojiCounts);
  }

  public static ReactionSummaryResult empty(String targetKey) {
    return ReactionSummaryResult.builder()
        .targetKey(targetKey)
        .reactionCount(0L)
        .emojiCounts(List.of())
        .build();
  }

  @Getter
  public static class EmojiCount {
    private final String emojiType;
    private final String reactionEmojiId;
    private final String name;
    private final String imageKey;
    private final long count;
    private final String myReactionId;

    @Builder
    private EmojiCount(
        String emojiType, String reactionEmojiId, String name, String imageKey, long count, String myReactionId) {
      this.myReactionId = myReactionId;
      this.emojiType = emojiType;
      this.reactionEmojiId = reactionEmojiId;
      this.name = name;
      this.imageKey = imageKey;
      this.count = count;
    }
  }
}
