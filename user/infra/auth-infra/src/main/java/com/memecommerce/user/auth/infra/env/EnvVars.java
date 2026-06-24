package com.memecommerce.user.auth.infra.env;

import lombok.Builder;
import lombok.Getter;

@Getter
public final class EnvVars {
  private final String domain;
  private final String clientId;
  private final String clientSecret;
  private final String redirectUri;
  private final String redirectAfterLogin;
  private final String cookieDomain;
  private final String refreshTtlSecStr;
  private final String tokenEndpoint;

  @Builder
  private EnvVars(
      String domain, String clientId, String clientSecret,
      String redirectUri, String redirectAfterLogin, String cookieDomain,
      String refreshTtlSecStr, String tokenEndpoint) {
    this.domain = domain;
    this.clientId = clientId;
    this.clientSecret = clientSecret;
    this.redirectUri = redirectUri;
    this.redirectAfterLogin = redirectAfterLogin;
    this.cookieDomain = cookieDomain;
    this.refreshTtlSecStr = refreshTtlSecStr;
    this.tokenEndpoint = tokenEndpoint;
  }

  public static EnvVars of(
      String domain, String clientId, String clientSecret,
      String redirectUri, String redirectAfterLogin, String cookieDomain,
      String refreshTtlSecStr, String tokenEndpoint){
    return EnvVars.builder()
        .domain(domain)
        .clientId(clientId)
        .clientSecret(clientSecret)
        .redirectUri(redirectUri)
        .redirectAfterLogin(redirectAfterLogin)
        .cookieDomain(cookieDomain)
        .refreshTtlSecStr(refreshTtlSecStr)
        .tokenEndpoint(tokenEndpoint)
        .build();
  }
}
