package com.memecommerce.user.port.cognito.usecase.request;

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
    requireNonBlank("tokenEndpoint", tokenEndpoint);
    requireNonBlank("clientId", clientId);
    requireNonBlank("redirectUri", redirectUri);
    requireNonBlank("code", code);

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

  private String requireNonBlank(String fieldName, String value) {
    if (value == null || value.isBlank())
      throw new IllegalArgumentException(fieldName + "는(은) 필수 입력값입니다.");
    return value;
  }
}
