package com.memecommerce.session.port.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;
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
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.refreshToken = ValidationAssert.requireNonBlank("refreshToken", refreshToken);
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
