package com.memecommerce.memeemoji.port.export.usecase.command;

import com.memecommerce.common.contract.ContentTextAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class CreateMemeEmojiDraftCommand {
  private final String sub;
  private final String memeId;
  private final String emojiPackId;
  private final String description;
  private final String emojiIllustrator;
  private final String name;

  @Builder
  private CreateMemeEmojiDraftCommand(String sub, String memeId, String emojiPackId,
      String description, String emojiIllustrator, String name) {
    this.sub = sub;
    this.memeId = memeId;
    this.emojiPackId = emojiPackId;
    ContentTextAssert.requireDescription("설명", description);
    this.description = description;
    this.emojiIllustrator = emojiIllustrator;
    ContentTextAssert.requireTitle("이름", name);
    this.name = name;
  }

  public static CreateMemeEmojiDraftCommand of(
      String sub, String memeId, String emojiPackId,
      String description, String emojiIllustrator, String name) {
    return CreateMemeEmojiDraftCommand.builder()
        .sub(sub)
        .memeId(memeId)
        .emojiPackId(emojiPackId)
        .description(description)
        .emojiIllustrator(emojiIllustrator)
        .name(name)
        .build();
  }
}
