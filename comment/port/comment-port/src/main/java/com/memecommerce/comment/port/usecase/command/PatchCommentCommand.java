package com.memecommerce.comment.port.usecase.command;

import com.memecommerce.comment.port.usecase.request.PatchCommentRequest;
import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class PatchCommentCommand {

  private final String sub;
  private final String role;
  private final String id;
  private final String content;

  @Builder
  private PatchCommentCommand(
      String sub, String role, String id, String content){
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.role = role == null || role.isBlank() ? "USER" : role;
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.content = ValidationAssert.requireNonBlank("content", content);
  }

  public static PatchCommentCommand from(PatchCommentRequest request){
    return PatchCommentCommand.builder()
        .sub(request.getSub())
        .role(request.getRole())
        .id(request.getId())
        .content(request.getContent())
        .build();
  }
}
