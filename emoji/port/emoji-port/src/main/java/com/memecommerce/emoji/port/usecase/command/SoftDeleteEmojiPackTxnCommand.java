package com.memecommerce.emoji.port.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class SoftDeleteEmojiPackTxnCommand {

  private final String id;
  private final String ownerSub;
  private final String catalogPayloadToJson;
  private final Long expectedVer;

  @Builder
  private SoftDeleteEmojiPackTxnCommand(
      String id, String ownerSub, String catalogPayloadToJson, Long expectedVer) {
    this.id = ValidationAssert.requireNonNull("id", id);
    this.ownerSub = ValidationAssert.requireNonNull("ownerSub", ownerSub);
    this.catalogPayloadToJson =
        ValidationAssert.requireNonNull("catalogPayloadToJson", catalogPayloadToJson);
    this.expectedVer = ValidationAssert.requireNonNegative("expectedVer", expectedVer);
  }

  public static SoftDeleteEmojiPackTxnCommand of(
      String id, String ownerSub, String catalogPayloadToJson, Long expectedVer) {
    return SoftDeleteEmojiPackTxnCommand.builder()
        .id(id)
        .ownerSub(ownerSub)
        .catalogPayloadToJson(catalogPayloadToJson)
        .expectedVer(expectedVer)
        .build();
  }
}