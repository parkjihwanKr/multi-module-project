package com.memecommerce.post.port.usecase.response;

import com.memecommerce.post.domain.entity.Post;
import java.time.Instant;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class GetPublicPostSummaryResponse {
  private final String id;
  private final String title;
  private final int commentCount;
  private final int reactionCount;
  private final boolean pinned;
  private final String fixedUntil;

  @Builder
  private GetPublicPostSummaryResponse(String id, String title, int commentCount, int reactionCount,
      boolean pinned, Instant fixedUntil) {
    this.id = id;
    this.title = title;
    this.commentCount = commentCount;
    this.reactionCount = reactionCount;
    this.pinned = pinned;
    this.fixedUntil = PostResponseSupport.isoInstant(fixedUntil);
  }

  public static GetPublicPostSummaryResponse from(Post post){
    return GetPublicPostSummaryResponse.builder()
        .id(post.getId())
        .title(post.getTitle())
        .commentCount(post.getCommentCount())
        .reactionCount(post.getReactionCount())
        .pinned(post.isPinned())
        .fixedUntil(post.getFixedUntil())
        .build();
  }
}
