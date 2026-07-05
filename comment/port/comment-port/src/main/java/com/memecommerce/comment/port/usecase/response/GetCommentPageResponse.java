package com.memecommerce.comment.port.usecase.response;

import com.memecommerce.comment.domain.entity.Comment;
import com.memecommerce.common.contract.response.UseCaseSupport;
import java.time.Instant;
import lombok.Builder;
import lombok.Getter;

@Getter
public class GetCommentPageResponse {
  private final String id;
  private final String postId;
  private final String parentCommentId;
  private final String rootCommentId;
  private final String userSub;
  private final String content;
  private final int replyCount;
  private final int reactionCount;
  private final String createdAt;
  private final String updatedAt;

  @Builder
  private GetCommentPageResponse(
      String id,
      String postId,
      String parentCommentId,
      String rootCommentId,
      String userSub,
      String content,
      int replyCount,
      int reactionCount,
      Instant createdAt,
      Instant updatedAt) {
    this.id = id;
    this.postId = postId;
    this.parentCommentId = parentCommentId;
    this.rootCommentId = rootCommentId;
    this.userSub = userSub;
    this.content = content;
    this.replyCount = replyCount;
    this.reactionCount = reactionCount;
    this.createdAt = UseCaseSupport.isoInstant(createdAt);
    this.updatedAt = UseCaseSupport.isoInstant(updatedAt);
  }

  public static GetCommentPageResponse from(Comment comment) {
    if (comment == null) return null;
    return GetCommentPageResponse.builder()
        .id(comment.getId())
        .postId(comment.getPostId())
        .parentCommentId(comment.getParentCommentId())
        .rootCommentId(comment.getRootCommentId())
        .userSub(comment.getUserSub())
        .content(comment.getContent())
        .replyCount(comment.getReplyCount())
        .reactionCount(comment.getReactionCount())
        .createdAt(comment.getCreatedAt())
        .updatedAt(comment.getUpdatedAt())
        .build();
  }
}
