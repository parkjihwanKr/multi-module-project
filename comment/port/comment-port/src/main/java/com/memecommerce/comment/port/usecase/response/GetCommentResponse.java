package com.memecommerce.comment.port.usecase.response;

import com.memecommerce.comment.domain.entity.Comment;
import java.time.Instant;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class GetCommentResponse {
  private final String id;
  private final String postId;
  private final String parentCommentId;
  private final String rootCommentId;
  private final String userSub;
  private final String content;
  private final int replyCount;
  private final String createdAt;
  private final String updatedAt;

  @Builder
  private GetCommentResponse(
      String id,
      String postId,
      String parentCommentId,
      String rootCommentId,
      String userSub,
      String content,
      int replyCount,
      Instant createdAt,
      Instant updatedAt) {
    this.id = id;
    this.postId = postId;
    this.parentCommentId = parentCommentId;
    this.rootCommentId = rootCommentId;
    this.userSub = userSub;
    this.content = content;
    this.replyCount = replyCount;
    this.createdAt = isoInstant(createdAt);
    this.updatedAt = isoInstant(updatedAt);
  }

  public static GetCommentResponse from(Comment comment) {
    if (comment == null) return null;
    return GetCommentResponse.builder()
        .id(comment.getId())
        .postId(comment.getPostId())
        .parentCommentId(comment.getParentCommentId())
        .rootCommentId(comment.getRootCommentId())
        .userSub(comment.getUserSub())
        .content(comment.getContent())
        .replyCount(comment.getReplyCount())
        .createdAt(comment.getCreatedAt())
        .updatedAt(comment.getUpdatedAt())
        .build();
  }

  private static String isoInstant(Instant value) {
    return value == null ? null : value.toString();
  }
}
