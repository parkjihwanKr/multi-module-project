package com.memecommerce.session.port.usecase.command;

import com.memecommerce.common.domain.DomainAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class CreateSessionCommand {
  private final String sub;
  private final String refreshToken;
  private final long refreshTtlSec;

  @Builder
  private CreateSessionCommand(
      String sub, String refreshToken, long refreshTtlSec){
    DomainAssert.requireNonBlank("sub", sub);
    DomainAssert.requireNonBlank("refreshToken", refreshToken);

    this.sub = sub;
    this.refreshToken = refreshToken;
    this.refreshTtlSec = refreshTtlSec;
  }

  public static CreateSessionCommand of(
      String sub, String refreshToken, long refreshTtlSec){
    return CreateSessionCommand.builder()
        .sub(sub)
        .refreshToken(refreshToken)
        .refreshTtlSec(refreshTtlSec)
        .build();
  }
}
