package com.memecommerce.emoji.port.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class PatchEmojiPackCommand {
  private final String id;
  private final String name;
  private final String description;
  private final String ownerSub;
  private final List<PatchEmojiImageCommand> emojiImageRefList;
  private final Long expectedVer;
  private final String catalogPayloadToJson;

  @Builder
  private PatchEmojiPackCommand(
      String id, String name, String description, String ownerSub,
      List<PatchEmojiImageCommand> emojiImageRefList, Long expectedVer, String catalogPayloadToJson) {
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.name = ValidationAssert.requireNonBlank("name", name);
    this.description = description;
    this.ownerSub = ValidationAssert.requireNonBlank("ownerSub", ownerSub);
    this.emojiImageRefList = emojiImageRefList;
    ValidationAssert.requireTrue(
        !emojiImageRefList.isEmpty(),
        "emojiImageRefList must not be empty");
    ValidationAssert.requireTrue(
        expectedVer != null && expectedVer > 0L,
        "expectedVer must be positive");
    this.expectedVer = expectedVer;
    this.catalogPayloadToJson = catalogPayloadToJson;
  }

  public static PatchEmojiPackCommand of(
      String id, String ownerSub, String name, String description,
      List<PatchEmojiImageCommand> emojiImageRefList, Long expectedVer, String catalogPayloadToJson) {
    return PatchEmojiPackCommand.builder()
        .id(id)
        .name(name)
        .description(description)
        .ownerSub(ownerSub)
        .emojiImageRefList(emojiImageRefList)
        .expectedVer(expectedVer)
        .catalogPayloadToJson(catalogPayloadToJson)
        .build();
  }
}
