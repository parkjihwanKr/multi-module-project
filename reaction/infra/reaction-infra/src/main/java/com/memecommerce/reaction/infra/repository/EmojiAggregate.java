package com.memecommerce.reaction.infra.repository;

import com.memecommerce.reaction.port.usecase.result.ReactionSummaryResult;
import java.time.Instant;
import lombok.Getter;

@Getter
final class EmojiAggregate {
  private final String emojiType;
  private final String reactionEmojiId;
  private long count;
  private String myReactionId;
  private Instant oldestAt;
  private Instant latestAt;

  EmojiAggregate(String emojiType, String reactionEmojiId) {
    this.emojiType = emojiType;
    this.reactionEmojiId = reactionEmojiId;
  }

  void add(Instant createdAt, String viewerReactionId) {
    if (viewerReactionId != null) myReactionId = viewerReactionId;
    count++;
    if (createdAt == null) {
      return;
    }
    if (oldestAt == null || createdAt.isBefore(oldestAt)) {
      oldestAt = createdAt;
    }
    if (latestAt == null || createdAt.isAfter(latestAt)) {
      latestAt = createdAt;
    }
  }

  long count() {
    return count;
  }

  String reactionEmojiId() {
    return reactionEmojiId;
  }

  Instant oldestAt() {
    return oldestAt;
  }

  Instant latestAt() {
    return latestAt;
  }

  ReactionSummaryResult.EmojiCount toEmojiCount() {
    return ReactionSummaryResult.EmojiCount.builder()
        .emojiType(emojiType)
        .reactionEmojiId(reactionEmojiId)
        .count(count)
        .myReactionId(myReactionId)
        .build();
  }
}
