package com.memecommerce.file.port.export.usecase.command.user;

import lombok.Builder;
import lombok.Getter;

@Getter
public class ReplaceUserFileCommand {
  private final String sub;
  private final String pubId;
  private final String ownerNickname;

  @Builder
  private ReplaceUserFileCommand(String sub, String pubId, String ownerNickname) {
    this.sub = sub;
    this.pubId = pubId;
    this.ownerNickname = ownerNickname;
  }

  public static ReplaceUserFileCommand of(String sub, String pubId, String ownerNickname) {
    return ReplaceUserFileCommand.builder()
        .sub(sub)
        .pubId(pubId)
        .ownerNickname(ownerNickname)
        .build();
  }
}
