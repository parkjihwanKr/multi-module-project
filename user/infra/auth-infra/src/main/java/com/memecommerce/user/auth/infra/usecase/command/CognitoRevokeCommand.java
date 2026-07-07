package com.memecommerce.user.auth.infra.usecase.command;

import com.memecommerce.user.port.cognito.usecase.request.CognitoRevokeRequest;
import lombok.Builder;
import lombok.Getter;

@Getter
public class CognitoRevokeCommand {
  private final String revokeEndpoint;
  private final String clientId;
  private final String clientSecret;
  private final String refreshToken;

  @Builder
  private CognitoRevokeCommand(
      String revokeEndpoint, String clientId, String clientSecret, String refreshToken) {
    this.revokeEndpoint = revokeEndpoint;
    this.clientId = clientId;
    this.clientSecret = clientSecret;
    this.refreshToken = refreshToken;
  }

  public static CognitoRevokeCommand of(
      String revokeEndpoint, String clientId, String clientSecret, String refreshToken) {
    return CognitoRevokeCommand.builder()
        .revokeEndpoint(revokeEndpoint)
        .clientId(clientId)
        .clientSecret(clientSecret)
        .refreshToken(refreshToken)
        .build();
  }
}
