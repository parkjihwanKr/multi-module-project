package com.memecommerce.file.port.usecase.command.user;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class ReplaceUserFileCommand {
  private final String sub;
  private final String pubId;
  private final String ownerNickname;

  @Builder
  private ReplaceUserFileCommand(String sub, String pubId, String ownerNickname) {
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.pubId = ValidationAssert.requireNonBlank("pubId", pubId);
    this.ownerNickname = ValidationAssert.requireNonBlank("ownerNickname", ownerNickname);
  }

  public static ReplaceUserFileCommand of(String sub, String pubId, String ownerNickname) {
    return ReplaceUserFileCommand.builder()
        .sub(sub)
        .pubId(pubId)
        .ownerNickname(ownerNickname)
        .build();
  }
}
