package com.memecommerce.memeemoji.port.export.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class SubmitMemeEmojiFinalsCommand {

  private final String id;
  private final String emojiIllustrator;
  private final List<MemeEmojiImageCommand> imageRefs;

  @Builder
  private SubmitMemeEmojiFinalsCommand(
      String id, String emojiIllustrator, List<MemeEmojiImageCommand> imageRefs) {
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.emojiIllustrator = ValidationAssert.requireNonBlank("emojiIllustrator", emojiIllustrator);
    this.imageRefs = List.copyOf(ValidationAssert.requireNonNull("imageRefs", imageRefs));
    if (this.imageRefs.isEmpty()) {
      throw new IllegalArgumentException("imageRefs는 비어있을 수 없습니다.");
    }
  }

  public static SubmitMemeEmojiFinalsCommand of(
      String id, String emojiIllustrator, List<MemeEmojiImageCommand> imageRefs) {
    return builder().id(id).emojiIllustrator(emojiIllustrator).imageRefs(imageRefs).build();
  }
}
