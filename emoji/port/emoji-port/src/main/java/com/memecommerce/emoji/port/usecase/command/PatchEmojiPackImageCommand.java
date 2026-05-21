package com.memecommerce.emoji.port.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class PatchEmojiPackImageCommand {
  private final String emojiPackId;
  private final String ownerSub;
  private final String name;
  private final String description;
  private final String emojiImageId;
  private final List<PatchEmojiImageCommand> emojiImageRefList;
  private final Long expectedVer;

  @Builder
  private PatchEmojiPackImageCommand(
      String emojiPackId,
      String ownerSub,
      String name,
      String description,
      String emojiImageId,
      List<PatchEmojiImageCommand> emojiImageRefList,
      Long expectedVer) {
    this.emojiPackId = ValidationAssert.requireNonBlank("emojiPackId", emojiPackId);
    this.ownerSub = ValidationAssert.requireNonBlank("ownerSub", ownerSub);
    this.name = ValidationAssert.requireNonBlank("name", name);
    this.description = description;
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

  public static PatchEmojiPackImageCommand of(
      String emojiPackId,
      String ownerSub,
      String name,
      String description,
      String emojiImageId,
      List<PatchEmojiImageCommand> emojiImageRefList,
      Long expectedVer) {
    return PatchEmojiPackImageCommand.builder()
        .emojiPackId(emojiPackId)
        .ownerSub(ownerSub)
        .name(name)
        .description(description)
        .emojiImageId(emojiImageId)
        .emojiImageRefList(emojiImageRefList)
        .expectedVer(expectedVer)
        .build();
  }
}
