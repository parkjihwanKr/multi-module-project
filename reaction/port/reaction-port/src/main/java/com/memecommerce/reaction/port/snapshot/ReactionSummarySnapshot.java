package com.memecommerce.reaction.port.snapshot;

import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class ReactionSummarySnapshot {
  private final String targetKey;
  private final long reactionCount;
  private final List<EmojiCount> emojiCounts;

  @Builder
  private ReactionSummarySnapshot(
      String targetKey, long reactionCount, List<EmojiCount> emojiCounts) {
    this.targetKey = targetKey;
    this.reactionCount = reactionCount;
    this.emojiCounts = emojiCounts == null ? List.of() : List.copyOf(emojiCounts);
  }

  public static ReactionSummarySnapshot empty(String targetKey) {
    return ReactionSummarySnapshot.builder()
        .targetKey(targetKey)
        .reactionCount(0L)
        .emojiCounts(List.of())
        .build();
  }

  @Getter
  public static class EmojiCount {
    private final String emojiType;
    private final String reactionEmojiId;
    private final long count;

    @Builder
    private EmojiCount(String emojiType, String reactionEmojiId, long count) {
      this.emojiType = emojiType;
      this.reactionEmojiId = reactionEmojiId;
      this.count = count;
    }
  }
}
