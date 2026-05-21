package com.memecommerce.emoji.app.support;

import com.memecommerce.emoji.port.usecase.command.PatchEmojiImageCommand;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class PatchEmojiImagePlan {
  private final List<PatchEmojiImageCommand> emojiImageCommands;
  private final List<String> newFileKeys;
  private final List<String> oldFileKeys;

  @Builder
  private PatchEmojiImagePlan(
      List<PatchEmojiImageCommand> emojiImageCommands,
      List<String> newFileKeys,
      List<String> oldFileKeys) {
    this.emojiImageCommands = emojiImageCommands;
    this.newFileKeys = newFileKeys;
    this.oldFileKeys = oldFileKeys;
  }

  public static PatchEmojiImagePlan from(
      List<PatchEmojiImageCommand> emojiImageCommands,
      List<String> newFileKeys,
      List<String> oldFileKeys) {
    return PatchEmojiImagePlan.builder()
        .emojiImageCommands(emojiImageCommands)
        .newFileKeys(newFileKeys)
        .oldFileKeys(oldFileKeys)
        .build();
  }
}
