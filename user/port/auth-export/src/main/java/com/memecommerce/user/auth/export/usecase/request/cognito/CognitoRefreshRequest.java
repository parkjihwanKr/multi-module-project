package com.memecommerce.user.auth.export.usecase.request.cognito;

import lombok.Builder;
import lombok.Getter;

@Getter
public class CognitoRefreshRequest {
  private final String tokenEndpoint;
  private final String clientId;
  private final String clientSecret;
  private final String refreshToken;

  @Builder
  private CognitoRefreshRequest(
      String tokenEndpoint, String clientId, String clientSecret, String refreshToken) {
    this.tokenEndpoint = tokenEndpoint;
    this.clientId = clientId;
    this.clientSecret = clientSecret;
    this.refreshToken = refreshToken;
  }

  public static CognitoRefreshRequest of(
      String tokenEndpoint, String clientId, String clientSecret, String refreshToken) {
    return CognitoRefreshRequest.builder()
        .tokenEndpoint(tokenEndpoint)
        .clientId(clientId)
        .clientSecret(clientSecret)
        .refreshToken(refreshToken)
        .build();
  }
}
