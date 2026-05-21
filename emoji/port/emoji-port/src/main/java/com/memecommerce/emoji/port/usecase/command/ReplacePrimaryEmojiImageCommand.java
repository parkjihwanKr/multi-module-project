package com.memecommerce.emoji.port.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class ReplacePrimaryEmojiImageCommand {
  private final String emojiPackId;
  private final String ownerSub;
  private final String emojiImageId;
  private final List<PatchEmojiImageCommand> emojiImageRefList;
  private final Long expectedVer;

  @Builder
  private ReplacePrimaryEmojiImageCommand(
      String emojiPackId,
      String ownerSub,
      String emojiImageId,
      List<PatchEmojiImageCommand> emojiImageRefList,
      Long expectedVer) {
    this.emojiPackId = ValidationAssert.requireNonBlank("emojiPackId", emojiPackId);
    this.ownerSub = ValidationAssert.requireNonBlank("ownerSub", ownerSub);
    this.emojiImageId = ValidationAssert.requireNonBlank("emojiImageId", emojiImageId);
    ValidationAssert.requireTrue(
        emojiImageRefList != null,
        "emojiImageRefList must not be null");
    this.emojiImageRefList = List.copyOf(emojiImageRefList);
    ValidationAssert.requireTrue(
        !this.emojiImageRefList.isEmpty(),
        "emojiImageRefList must not be empty");
    ValidationAssert.requireTrue(
        expectedVer != null && expectedVer > 0L,
        "expectedVer must be positive");
    this.expectedVer = expectedVer;
  }

  public static ReplacePrimaryEmojiImageCommand of(
      String emojiPackId,
      String ownerSub,
      String emojiImageId,
      List<PatchEmojiImageCommand> emojiImageRefList,
      Long expectedVer) {
    return ReplacePrimaryEmojiImageCommand.builder()
        .emojiPackId(emojiPackId)
        .ownerSub(ownerSub)
        .emojiImageId(emojiImageId)
        .emojiImageRefList(emojiImageRefList)
        .expectedVer(expectedVer)
        .build();
  }
}
