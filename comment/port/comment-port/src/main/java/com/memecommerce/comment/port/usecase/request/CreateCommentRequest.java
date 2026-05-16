package com.memecommerce.comment.port.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class CreateCommentRequest {
  private final String sub;
  private final String role;
  private final String postId;
  private final String content;
  @Builder
  private CreateCommentRequest(
      String sub, String role, String postId, String content){
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.role = role == null || role.isBlank() ? "USER" : role;
    this.postId = ValidationAssert.requireNonBlank("postId", postId);
    this.content = ValidationAssert.requireNonBlank("content", content);
  }
  public static CreateCommentRequest of(
      String sub, String role, String postId, String content){
    return CreateCommentRequest.builder()
        .sub(sub)
        .role(role)
        .postId(postId)
        .content(content)
        .build();
  }
}
