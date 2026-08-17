package com.memecommerce.memeemoji.port.export.usecase.command;

import lombok.Builder;
import lombok.Getter;

@Getter
public class PatchMemeEmojiPackStatusCommand {
  private final String id;
  private final String previousStatus;
  private final String nextStatus;

  @Builder
  private PatchMemeEmojiPackStatusCommand(
      String id, String previousStatus, String nextStatus) {
    this.id = id;
    this.previousStatus = previousStatus;
    this.nextStatus = nextStatus;
  }

  public static PatchMemeEmojiPackStatusCommand of(
      String id, String previousStatus, String nextStatus) {
    return PatchMemeEmojiPackStatusCommand.builder()
        .id(id)
        .previousStatus(previousStatus)
        .nextStatus(nextStatus)
        .build();
  }
}
