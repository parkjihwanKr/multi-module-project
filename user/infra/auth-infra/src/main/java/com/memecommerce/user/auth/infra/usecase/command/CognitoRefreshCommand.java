package com.memecommerce.user.auth.infra.usecase.command;

import lombok.Builder;
import lombok.Getter;

@Getter
public class CognitoRefreshCommand {
  private final String tokenEndpoint;
  private final String clientId;
  private final String clientSecret;
  private final String refreshToken;

  @Builder
  private CognitoRefreshCommand(
      String tokenEndpoint, String clientId, String clientSecret, String refreshToken) {
    this.tokenEndpoint = tokenEndpoint;
    this.clientId = clientId;
    this.clientSecret = clientSecret;
    this.refreshToken = refreshToken;
  }

  public static CognitoRefreshCommand of(
      String tokenEndpoint, String clientId, String clientSecret, String refreshToken) {
    return CognitoRefreshCommand.builder()
        .tokenEndpoint(tokenEndpoint)
        .clientId(clientId)
        .clientSecret(clientSecret)
        .refreshToken(refreshToken)
        .build();
  }
}
