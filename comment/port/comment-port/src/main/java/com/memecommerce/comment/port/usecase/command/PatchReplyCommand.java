package com.memecommerce.comment.port.usecase.command;

import com.memecommerce.comment.port.usecase.request.PatchReplyRequest;
import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class PatchReplyCommand {

  private final String sub;
  private final String role;
  private final String id;
  // rootId가 아닌, parentId
  private final String commentParentId;
  private final String content;

  @Builder
  private PatchReplyCommand(
      String sub, String commentParentId, String role, String id, String content){
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.commentParentId
        = ValidationAssert.requireNonBlank("commentParentId", commentParentId);
    this.role = role == null || role.isBlank() ? "USER" : role;
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.content = ValidationAssert.requireNonBlank("content", content);
  }

  public static PatchReplyCommand from(PatchReplyRequest request){
    return PatchReplyCommand.builder()
        .sub(request.getSub())
        .commentParentId(request.getCommentParentId())
        .role(request.getRole())
        .id(request.getId())
        .content(request.getContent())
        .build();
  }
}
