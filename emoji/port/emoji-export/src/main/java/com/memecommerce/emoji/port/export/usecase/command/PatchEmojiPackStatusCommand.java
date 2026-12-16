package com.memecommerce.emoji.port.export.usecase.command;

import lombok.Builder;
import lombok.Getter;

@Getter
public class PatchEmojiPackStatusCommand {
  private final String id;
  private final String previousStatus;
  private final String nextStatus;

  @Builder
  private PatchEmojiPackStatusCommand(
      String id, String previousStatus, String nextStatus) {
    this.id = id;
    this.previousStatus = previousStatus;
    this.nextStatus = nextStatus;
  }

  public static PatchEmojiPackStatusCommand of(
      String id, String previousStatus, String nextStatus) {
    return PatchEmojiPackStatusCommand.builder()
        .id(id)
        .previousStatus(previousStatus)
        .nextStatus(nextStatus)
        .build();
  }
}
