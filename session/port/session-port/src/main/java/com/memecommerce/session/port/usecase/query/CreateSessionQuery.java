package com.memecommerce.session.port.usecase.query;

import com.memecommerce.common.domain.DomainAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class CreateSessionQuery {
  private final String sub;
  private final String refreshToken;
  private final long refreshTtlSec;

  @Builder
  private CreateSessionQuery(
      String sub, String refreshToken, long refreshTtlSec){
    DomainAssert.requireNonBlank("sub", sub);
    DomainAssert.requireNonBlank("refreshToken", refreshToken);

    this.sub = sub;
    this.refreshToken = refreshToken;
    this.refreshTtlSec = refreshTtlSec;
  }

  public static CreateSessionQuery of(
      String sub, String refreshToken, long refreshTtlSec){
    return CreateSessionQuery.builder()
        .sub(sub)
        .refreshToken(refreshToken)
        .refreshTtlSec(refreshTtlSec)
        .build();
  }
}
