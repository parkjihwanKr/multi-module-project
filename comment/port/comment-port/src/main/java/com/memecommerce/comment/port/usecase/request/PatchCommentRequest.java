package com.memecommerce.comment.port.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class PatchCommentRequest {

  private final String sub;
  private final String role;
  private final String id;
  private final String content;

  @Builder
  private PatchCommentRequest(
    String sub, String role, String id, String content){
      this.sub = ValidationAssert.requireNonBlank("sub", sub);
      this.role = role == null || role.isBlank() ? "USER" : role;
      this.id = ValidationAssert.requireNonBlank("id", id);
      this.content = ValidationAssert.requireNonBlank("content", content);
  }
  
  public static PatchCommentRequest of(
      String sub, String role, String id, String content){
    return PatchCommentRequest.builder()
        .sub(sub)
        .role(role)
        .id(id)
        .content(content)
        .build();
  }
}
