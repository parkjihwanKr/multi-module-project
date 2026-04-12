package com.memecommerce.memeemoji.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class CreateMemeEmojiCommand {

  private final String id;
  private final String ownerSub;

  @Builder
  private CreateMemeEmojiCommand(String id, String ownerSub) {
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.ownerSub = ValidationAssert.requireNonBlank("ownerSub", ownerSub);
  }

  public static CreateMemeEmojiCommand of(String id, String ownerSub) {
    return CreateMemeEmojiCommand.builder()
        .id(id)
        .ownerSub(ownerSub)
        .build();
  }
}
