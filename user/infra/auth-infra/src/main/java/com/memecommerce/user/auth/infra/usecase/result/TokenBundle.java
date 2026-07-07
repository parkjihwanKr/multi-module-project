package com.memecommerce.user.auth.infra.usecase.result;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class TokenBundle {
  private final String accessToken;
  private final String refreshToken;
  private final String idToken;
  private final int expiresInSec;

  public static TokenBundle of(String access, String refresh, String idToken, int expiresIn){
    return builder()
        .accessToken(access)
        .refreshToken(refresh)
        .idToken(idToken)
        .expiresInSec(expiresIn)
        .build();
  }
}
