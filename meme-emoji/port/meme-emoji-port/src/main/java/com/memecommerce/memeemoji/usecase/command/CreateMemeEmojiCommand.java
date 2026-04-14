package com.memecommerce.memeemoji.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiStatus;
import lombok.Builder;
import lombok.Getter;

@Getter
public class CreateMemeEmojiCommand {

  private final String id;
  private final String ownerSub;
  private final MemeEmojiStatus fromStatus;

  @Builder
  private CreateMemeEmojiCommand(String id, String ownerSub, MemeEmojiStatus fromStatus) {
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.ownerSub = ValidationAssert.requireNonBlank("ownerSub", ownerSub);
    this.fromStatus = ValidationAssert.requireNonNull("fromStatus", fromStatus);
  }

  public static CreateMemeEmojiCommand of(String id, String ownerSub, MemeEmojiStatus fromStatus) {
    return CreateMemeEmojiCommand.builder()
        .id(id)
        .ownerSub(ownerSub)
        .fromStatus(fromStatus)
        .build();
  }
}
