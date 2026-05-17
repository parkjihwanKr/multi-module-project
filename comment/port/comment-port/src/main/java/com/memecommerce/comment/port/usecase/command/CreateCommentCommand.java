package com.memecommerce.comment.port.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class CreateCommentCommand {

  private final String sub;
  private final String postId;
  private final String content;

  @Builder
  private CreateCommentCommand(String sub, String postId, String content){
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.postId = ValidationAssert.requireNonBlank("postId", postId);
    this.content = ValidationAssert.requireNonBlank("content", content);
  }
  public static CreateCommentCommand of(
      String sub, String postId, String content){
    return CreateCommentCommand.builder()
        .sub(sub)
        .postId(postId)
        .content(content)
        .build();
  }
}
