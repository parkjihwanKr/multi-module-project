package com.memecommerce.memeemoji.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class CreateMemeEmojiCommand {
  private final String ownerSub;
  private final String memeId;
  private final String emojiId;
  private final String name;
  private final String description;
  private final String details;

  @Builder
  private CreateMemeEmojiCommand(
      String ownerSub, String memeId, String emojiId, String name, String description, String details){
    this.ownerSub = ValidationAssert.requireNonBlank("ownerSub", ownerSub);
    this.memeId = ValidationAssert.requireNonBlank("memeId", memeId);
    this.emojiId = ValidationAssert.requireNonBlank("emojiId", emojiId);
    this.name = ValidationAssert.requireNonBlank("name", name);
    this.description = ValidationAssert.requireNonBlank("description", description);
    this.details = details;
  }

  public static CreateMemeEmojiCommand of(
      String ownerSub, String memeId, String emojiId, String name, String description, String details){
    return CreateMemeEmojiCommand.builder()
        .ownerSub(ownerSub)
        .memeId(memeId)
        .emojiId(emojiId)
        .name(name)
        .description(description)
        .details(details)
        .build();
  }
}
