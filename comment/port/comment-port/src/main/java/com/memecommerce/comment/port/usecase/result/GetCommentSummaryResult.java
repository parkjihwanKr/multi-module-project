package com.memecommerce.comment.port.usecase.result;

import com.memecommerce.common.contract.response.UseCaseSupport;
import java.time.Instant;
import lombok.Builder;
import lombok.Getter;

@Getter
public class GetCommentSummaryResult {

  private final String id;
  private final String content;
  private final int replyCount;
  private final int reactionCount;
  private final String createdAt;
  private final String updatedAt;

  // item 5~10개까지 고려 중
  // private final List<CommentReactionEmojiSummaryResult> reactionEmojis;
  @Builder
  public GetCommentSummaryResult(
      String id, String content, int replyCount, int reactionCount,
      Instant createdAt, Instant updatedAt) {
    this.id = id;
    this.content = content;
    this.replyCount = replyCount;
    this.reactionCount = reactionCount;
    this.createdAt = UseCaseSupport.isoInstant(createdAt);
    this.updatedAt = UseCaseSupport.isoInstant(updatedAt);
  }
}
