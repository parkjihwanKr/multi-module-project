package com.memecommerce.comment.port.usecase.command;

import com.memecommerce.comment.port.usecase.request.CreateReplyRequest;
import com.memecommerce.comment.domain.entity.Comment;
import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class CreateReplyCommand {
  private final String sub;
  private final String role;
  private final String postId;
  private final String parentCommentId;
  private final String rootCommentId;
  private final String content;
  @Builder
  private CreateReplyCommand(
      String sub, String role, String postId,
      String parentCommentId, String rootCommentId, String content){
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.role = role == null || role.isBlank() ? "USER" : role;
    this.postId = ValidationAssert.requireNonBlank("postId", postId);
    this.parentCommentId = ValidationAssert.requireNonBlank("parentCommentId", parentCommentId);
    this.rootCommentId = ValidationAssert.requireNonBlank("rootCommentId", rootCommentId);
    this.content = ValidationAssert.requireNonBlank("content", content);
  }

  public static CreateReplyCommand from(CreateReplyRequest request, Comment parentComment){
    String rootCommentId = parentComment.getRootCommentId();
    if (rootCommentId == null || rootCommentId.isBlank()) {
      rootCommentId = parentComment.getId();
    }
    return CreateReplyCommand.builder()
        .sub(request.getSub())
        .role(request.getRole())
        .postId(parentComment.getPostId())
        .parentCommentId(parentComment.getId())
        .rootCommentId(rootCommentId)
        .content(request.getContent())
        .build();
  }
}
