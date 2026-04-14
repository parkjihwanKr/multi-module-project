package com.memecommerce.memeemoji.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class PatchMemeEmojiCommand {

  private final String id;
  private final String ownerSub;
  private final String name;
  private final String description;
  private final String details;

  @Builder
  private PatchMemeEmojiCommand(
      String id, String ownerSub, String name, String description, String details) {
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.ownerSub = ValidationAssert.requireNonBlank("ownerSub", ownerSub);
    this.name = ValidationAssert.requireNonBlank("name", name);
    this.description = ValidationAssert.requireNonBlank("description", description);
    this.details = ValidationAssert.trimToNull(details);
  }

  public static PatchMemeEmojiCommand of(
      String id, String ownerSub, String name, String description, String details) {
    return PatchMemeEmojiCommand.builder()
        .id(id)
        .ownerSub(ownerSub)
        .name(name)
        .description(description)
        .details(details)
        .build();
  }
}
