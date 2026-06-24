package com.memecommerce.comment.port.usecase.response;

import com.memecommerce.comment.domain.entity.Comment;
import com.memecommerce.common.contract.response.UseCaseSupport;
import java.time.Instant;
import lombok.Builder;
import lombok.Getter;

@Getter
public class CreateReplyResponse {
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
  private CreateReplyResponse(
      String id,
      String postId,
      String parentCommentId,
      String rootCommentId,
      String userSub,
      String content,
      int replyCount,
      int reactionCount,
      Instant createdAt,
      Instant updatedAt){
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

  public static CreateReplyResponse from(Comment reply){
    if (reply == null) return null;
    return CreateReplyResponse.builder()
        .id(reply.getId())
        .postId(reply.getPostId())
        .parentCommentId(reply.getParentCommentId())
        .rootCommentId(reply.getRootCommentId())
        .userSub(reply.getUserSub())
        .content(reply.getContent())
        .replyCount(reply.getReplyCount())
        .reactionCount(reply.getReactionCount())
        .createdAt(reply.getCreatedAt())
        .updatedAt(reply.getUpdatedAt())
        .build();
  }

}
