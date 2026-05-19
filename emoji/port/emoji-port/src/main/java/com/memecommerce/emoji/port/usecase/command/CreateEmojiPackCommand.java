package com.memecommerce.emoji.port.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class CreateEmojiPackCommand {
  private final String name;
  private final String description;
  private final String ownerSub;
  private final boolean isDerivative;
  private final List<CreateEmojiImageCommand> emojiImageRefList;

  @Builder
  private CreateEmojiPackCommand(
      String name, String description, String ownerSub,
      boolean isDerivative, List<CreateEmojiImageCommand> emojiImageRefList) {
    this.name = ValidationAssert.requireNonBlank("name", name);
    this.description = description;
    this.ownerSub = ValidationAssert.requireNonBlank("ownerSub", ownerSub);
    this.emojiImageRefList = emojiImageRefList;
    this.isDerivative = isDerivative;
    ValidationAssert.requireTrue(
        !emojiImageRefList.isEmpty(),
        "emojiImageRefList must not be empty");
  }

  public static CreateEmojiPackCommand of(
      String name, String description, String ownerSub,
      boolean isDerivative, List<CreateEmojiImageCommand> emojiImageRefList) {
    return CreateEmojiPackCommand.builder()
        .name(name)
        .description(description)
        .ownerSub(ownerSub)
        .isDerivative(isDerivative)
        .emojiImageRefList(emojiImageRefList)
        .build();
  }
}