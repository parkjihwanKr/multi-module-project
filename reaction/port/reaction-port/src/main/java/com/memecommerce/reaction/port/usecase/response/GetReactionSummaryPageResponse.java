package com.memecommerce.reaction.port.usecase.response;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.reaction.port.usecase.result.ReactionSummaryResult;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class GetReactionSummaryPageResponse {
  private final String emojiType;
  private final String reactionEmojiId;
  private final String name;
  private final String imageKey;
  private final long count;
  private final String myReactionId;

  @Builder
  private GetReactionSummaryPageResponse(
      String emojiType, String reactionEmojiId, String name, String imageKey, long count, String myReactionId) {
    this.myReactionId = myReactionId;
    this.emojiType = emojiType;
    this.reactionEmojiId = reactionEmojiId;
    this.name = name;
    this.imageKey = imageKey;
    this.count = count;
  }

  public static PageResult<GetReactionSummaryPageResponse> pageOf(
      List<ReactionSummaryResult.EmojiCount> emojiCounts,
      String nextCursor,
      boolean hasMore) {
    List<GetReactionSummaryPageResponse> items =
        emojiCounts == null
            ? List.of()
            : emojiCounts.stream().map(GetReactionSummaryPageResponse::from).toList();

    return PageResult.of(items, nextCursor, hasMore);
  }

  public static GetReactionSummaryPageResponse from(
      ReactionSummaryResult.EmojiCount emojiCount) {
    return GetReactionSummaryPageResponse.builder()
        .emojiType(emojiCount.getEmojiType())
        .reactionEmojiId(emojiCount.getReactionEmojiId())
        .name(emojiCount.getName())
        .imageKey(emojiCount.getImageKey())
        .count(emojiCount.getCount())
        .myReactionId(emojiCount.getMyReactionId())
        .build();
  }
}
