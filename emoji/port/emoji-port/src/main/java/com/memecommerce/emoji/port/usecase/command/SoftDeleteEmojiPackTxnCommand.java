package com.memecommerce.emoji.port.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class SoftDeleteEmojiPackTxnCommand {
  private final String id;
  private final String catalogPayloadToJson;

  @Builder
  private SoftDeleteEmojiPackTxnCommand(String id, String catalogPayloadToJson) {
    this.id = ValidationAssert.requireNonNull("id", id);
    this.catalogPayloadToJson = ValidationAssert.requireNonNull("catalogPayloadToJson", catalogPayloadToJson);
  }

  public static SoftDeleteEmojiPackTxnCommand of(String id, String catalogPayloadToJson){
    return SoftDeleteEmojiPackTxnCommand.builder()
        .id(id)
        .catalogPayloadToJson(catalogPayloadToJson)
        .build();
  }
}
