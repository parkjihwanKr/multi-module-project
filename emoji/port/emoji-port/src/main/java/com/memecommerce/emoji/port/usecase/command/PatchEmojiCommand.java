package com.memecommerce.emoji.port.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class PatchEmojiCommand {
  private final String id;
  private final String name;
  private final String description;
  private final String ownerSub;
  private final List<PatchEmojiImageCommand> emojiImageRefList;

  @Builder
  private PatchEmojiCommand(
      String id, String name, String description, String ownerSub,
      List<PatchEmojiImageCommand> emojiImageRefList) {
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.name = ValidationAssert.requireNonBlank("name", name);
    this.description = description;
    this.ownerSub = ValidationAssert.requireNonBlank("ownerSub", ownerSub);
    this.emojiImageRefList = emojiImageRefList;
    ValidationAssert.requireTrue(
        !emojiImageRefList.isEmpty(),
        "emojiImageRefList must not be empty");
  }

  public static PatchEmojiCommand of(
      String id, String ownerSub, String name, String description,
      List<PatchEmojiImageCommand> emojiImageRefList) {
    return PatchEmojiCommand.builder()
        .id(id)
        .name(name)
        .description(description)
        .ownerSub(ownerSub)
        .emojiImageRefList(emojiImageRefList)
        .build();
  }
}