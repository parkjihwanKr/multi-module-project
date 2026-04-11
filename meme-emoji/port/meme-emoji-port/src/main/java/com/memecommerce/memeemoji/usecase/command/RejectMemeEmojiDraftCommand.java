package com.memecommerce.memeemoji.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class RejectMemeEmojiDraftCommand {

  private final String id;
  private final String reason;

  @Builder
  private RejectMemeEmojiDraftCommand(String id, String reason){
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.reason = ValidationAssert.requireNonBlank("reason", reason);
  }

  public static RejectMemeEmojiDraftCommand of(String id, String reason){
    return RejectMemeEmojiDraftCommand.builder()
        .id(id)
        .reason(reason)
        .build();
  }
}
