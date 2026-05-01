package com.memecommerce.session.port.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class DeleteSessionCommand {
  private final String sub;
  private final String sessionType;

  @Builder
  private DeleteSessionCommand(String sub, String sessionType){
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.sessionType = ValidationAssert.requireNonBlank("sessionType", sessionType);
  }

  public static DeleteSessionCommand of(String sub, String sessionType){
    return DeleteSessionCommand.builder()
        .sub(sub)
        .sessionType(sessionType)
        .build();
  }
}
