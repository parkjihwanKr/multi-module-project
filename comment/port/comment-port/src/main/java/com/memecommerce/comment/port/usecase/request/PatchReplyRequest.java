package com.memecommerce.comment.port.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class PatchReplyRequest {

  private final String sub;
  private final String role;
  private final String id;
  // rootId가 아닌, parentId
  private final String commentParentId;
  private final String content;

  @Builder
  private PatchReplyRequest(
      String sub, String commentParentId, String role, String id, String content){
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.commentParentId
        = ValidationAssert.requireNonBlank("commentParentId", commentParentId);
    this.role = role == null || role.isBlank() ? "USER" : role;
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.content = ValidationAssert.requireNonBlank("content", content);
  }

  public static PatchReplyRequest of(
      String sub, String commentParentId, String role, String id, String content){
    return PatchReplyRequest.builder()
        .sub(sub)
        .commentParentId(commentParentId)
        .role(role)
        .id(id)
        .content(content)
        .build();
  }
}
