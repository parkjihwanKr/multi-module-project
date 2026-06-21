package com.memecommerce.user.auth.export.usecase.request.cognito;

import com.memecommerce.common.domain.DomainAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class CognitoTokenRequest {
  private final String tokenEndpoint;
  private final String clientId;
  private final String clientSecret;
  private final String redirectUri;
  private final String code;

  @Builder
  private CognitoTokenRequest(
      String tokenEndpoint, String clientId, String clientSecret, String redirectUri, String code) {
    DomainAssert.requireNonBlank("tokenEndpoint", tokenEndpoint);
    DomainAssert.requireNonBlank("clientId", clientId);
    DomainAssert.requireNonBlank("redirectUri", redirectUri);
    DomainAssert.requireNonBlank("code", code);
    this.tokenEndpoint = tokenEndpoint;
    this.clientId = clientId;
    this.clientSecret = clientSecret;
    this.redirectUri = redirectUri;
    this.code = code;
  }

  public static CognitoTokenRequest of(
      String tokenEndpoint, String clientId, String clientSecret, String redirectUri, String code) {
    return CognitoTokenRequest.builder()
        .tokenEndpoint(tokenEndpoint)
        .clientId(clientId)
        .clientSecret(clientSecret)
        .redirectUri(redirectUri)
        .code(code)
        .build();
  }
}
