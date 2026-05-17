package com.memecommerce.comment.port.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class IncreaseReplyCountCommand {
  private final String commentId;
  private final int increment;

  @Builder
  private IncreaseReplyCountCommand(String commentId, int increment){
    this.commentId = ValidationAssert.requireNonBlank("commentId", commentId);
    this.increment = increment;
  }

  public static IncreaseReplyCountCommand of(String commentId){
    return IncreaseReplyCountCommand.builder()
        .commentId(commentId)
        .increment(1)
        .build();
  }
}
