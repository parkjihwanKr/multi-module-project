package com.memecommerce.memeemoji.port.usecase.command;

import lombok.Builder;
import lombok.Getter;

@Getter
public class RefundMemeEmojiCommand {

  private final String id;
  private final Long expectedVer;
  private final String reasonCode;

  @Builder
  private RefundMemeEmojiCommand(String id, Long expectedVer, String reasonCode) {
    this.id = id;
    this.expectedVer = expectedVer;
    this.reasonCode = reasonCode;
  }

  public static RefundMemeEmojiCommand of(String id, Long expectedVer, String reasonCode) {
    return RefundMemeEmojiCommand.builder()
        .id(id)
        .expectedVer(expectedVer)
        .reasonCode(reasonCode)
        .build();
  }
}
