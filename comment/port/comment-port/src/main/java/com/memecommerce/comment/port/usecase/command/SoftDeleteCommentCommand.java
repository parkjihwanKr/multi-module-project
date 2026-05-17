package com.memecommerce.comment.port.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class SoftDeleteCommentCommand {

  private final String id;
  private final String content;

  @Builder
  private SoftDeleteCommentCommand(String id, String content) {
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.content = ValidationAssert.requireNonBlank("content", content);
  }

  public static SoftDeleteCommentCommand of(String id, String content) {
    return SoftDeleteCommentCommand.builder()
        .id(id)
        .content(content)
        .build();
  }
}
