package com.memecommerce.memeemoji.port.usecase.command;

import com.memecommerce.common.contract.ContentTextAssert;
import com.memecommerce.common.contract.ValidationAssert;
import lombok.Getter;

@Getter
public final class CreateMemeEmojiDraftCommand {
  private final String sub;
  private final String memeId;
  private final String emojiPackId;
  private final String description;
  private final String ownerNickname;
  private final String emojiIllustrator;
  private final String name;

  private CreateMemeEmojiDraftCommand(
      String sub,
      String memeId,
      String emojiPackId,
      String description,
      String ownerNickname,
      String emojiIllustrator,
      String name) {
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.memeId = ValidationAssert.requireNonBlank("memeId", memeId);
    this.emojiPackId = ValidationAssert.requireNonBlank("emojiPackId", emojiPackId);
    ContentTextAssert.requireDescription("설명", description);
    this.description = ValidationAssert.requireNonBlank("description", description);
    this.ownerNickname = ValidationAssert.requireNonBlank("ownerNickname", ownerNickname);
    this.emojiIllustrator = ValidationAssert.requireNonBlank("emojiIllustrator", emojiIllustrator);
    ContentTextAssert.requireTitle("이름", name);
    this.name = ValidationAssert.requireNonBlank("name", name);
  }

  public static CreateMemeEmojiDraftCommand of(
      String sub,
      String memeId,
      String emojiPackId,
      String description,
      String ownerNickname,
      String emojiIllustrator,
      String name) {
    return new CreateMemeEmojiDraftCommand(
        sub, memeId, emojiPackId, description, ownerNickname, emojiIllustrator, name);
  }
}
