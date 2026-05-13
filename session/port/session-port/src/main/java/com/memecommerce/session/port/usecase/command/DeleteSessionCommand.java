package com.memecommerce.session.port.usecase.command;

import com.memecommerce.common.domain.DomainAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class DeleteSessionCommand {
  private final String sub;
  private final String sessionType;

  @Builder
  private DeleteSessionCommand(String sub, String sessionType){
    DomainAssert.requireNonBlank("sub", sub);
    DomainAssert.requireNonBlank("sessionType", sessionType);

    this.sub = sub;
    this.sessionType = sessionType;
  }

  public static DeleteSessionCommand of(String sub, String sessionType){
    return DeleteSessionCommand.builder()
        .sub(sub)
        .sessionType(sessionType)
        .build();
  }
}
