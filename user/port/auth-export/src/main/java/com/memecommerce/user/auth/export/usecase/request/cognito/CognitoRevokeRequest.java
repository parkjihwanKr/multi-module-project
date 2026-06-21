package com.memecommerce.user.auth.export.usecase.request.cognito;

import lombok.Builder;
import lombok.Getter;

@Getter
public class CognitoRevokeRequest {
  private final String revokeEndpoint;
  private final String clientId;
  private final String clientSecret;
  private final String refreshToken;

  @Builder
  private CognitoRevokeRequest(
      String revokeEndpoint, String clientId, String clientSecret, String refreshToken) {
    this.revokeEndpoint = revokeEndpoint;
    this.clientId = clientId;
    this.clientSecret = clientSecret;
    this.refreshToken = refreshToken;
  }

  public static CognitoRevokeRequest of(
      String revokeEndpoint, String clientId, String clientSecret, String refreshToken) {
    return CognitoRevokeRequest.builder()
        .revokeEndpoint(revokeEndpoint)
        .clientId(clientId)
        .clientSecret(clientSecret)
        .refreshToken(refreshToken)
        .build();
  }
}
