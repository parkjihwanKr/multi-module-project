package com.memecommerce.memeemoji.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class RejectMemeEmojiCommand {

  private final String id;
  private final String reason;

  @Builder
  private RejectMemeEmojiCommand(String id, String reason){
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.reason = ValidationAssert.requireNonBlank("reason", reason);
  }

  public static RejectMemeEmojiCommand of(String id, String reason){
    return RejectMemeEmojiCommand.builder()
        .id(id)
        .reason(reason)
        .build();
  }
}
