package com.memecommerce.emoji.port.usecase.command;

import lombok.Builder;
import lombok.Getter;

@Getter
public class RefundEmojiCommand {

  private final String id;
  private final Long expectedVer;
  private final String reasonCode;

  @Builder
  private RefundEmojiCommand(String id, Long expectedVer, String reasonCode) {
    this.id = id;
    this.expectedVer = expectedVer;
    this.reasonCode = reasonCode;
  }

  public static RefundEmojiCommand of(String id, Long expectedVer, String reasonCode) {
    return RefundEmojiCommand.builder()
        .id(id)
        .expectedVer(expectedVer)
        .reasonCode(reasonCode)
        .build();
  }
}
