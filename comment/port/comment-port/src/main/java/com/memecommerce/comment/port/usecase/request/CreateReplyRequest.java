package com.memecommerce.comment.port.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class CreateReplyRequest {
  private final String sub;
  private final String role;
  private final String commentId;
  private final String content;
  @Builder
  private CreateReplyRequest(
      String sub, String role, String commentId, String content){
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.role = role == null || role.isBlank() ? "USER" : role;
    this.commentId = ValidationAssert.requireNonBlank("commentId", commentId);
    this.content = ValidationAssert.requireNonBlank("content", content);
  }
  public static CreateReplyRequest of(
      String sub, String role, String commentId, String content){
    return CreateReplyRequest.builder()
        .sub(sub)
        .role(role)
        .commentId(commentId)
        .content(content)
        .build();
  }
}
