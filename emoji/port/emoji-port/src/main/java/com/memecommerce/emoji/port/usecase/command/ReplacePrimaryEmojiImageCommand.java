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
  private final String catalogPayload;

  @Builder
  private ReplacePrimaryEmojiImageCommand(
      String emojiPackId,
      String ownerSub,
      String emojiImageId,
      List<PatchEmojiImageCommand> emojiImageRefList,
      Long expectedVer,
      String catalogPayload) {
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
    this.catalogPayload = ValidationAssert.requireNonBlank("catalogPayload", catalogPayload);
  }

  public static ReplacePrimaryEmojiImageCommand of(
      String emojiPackId,
      String ownerSub,
      String emojiImageId,
      List<PatchEmojiImageCommand> emojiImageRefList,
      Long expectedVer,
      String catalogPayload) {
    return ReplacePrimaryEmojiImageCommand.builder()
        .emojiPackId(emojiPackId)
        .ownerSub(ownerSub)
        .emojiImageId(emojiImageId)
        .emojiImageRefList(emojiImageRefList)
        .expectedVer(expectedVer)
        .catalogPayload(catalogPayload)
        .build();
  }
}
