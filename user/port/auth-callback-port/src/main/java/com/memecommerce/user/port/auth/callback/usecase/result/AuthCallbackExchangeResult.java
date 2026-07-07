package com.memecommerce.user.port.auth.callback.usecase.result;

import com.memecommerce.user.port.auth.callback.usecase.status.AuthProcessStatus;
import lombok.Getter;

@Getter
public final class AuthCallbackExchangeResult {

  private final AuthProcessStatus status;
  private final String sub;
  private final String email;
  private final String name;
  private final String refreshToken;
  private final int refreshTtlSec;
  private final String redirectUrl;
  private final String cookieDomain;
  private final String message;

  private AuthCallbackExchangeResult(
      AuthProcessStatus status,
      String sub,
      String email,
      String name,
      String refreshToken,
      int refreshTtlSec,
      String redirectUrl,
      String cookieDomain,
      String message
  ) {
    this.status = status;
    this.sub = sub;
    this.email = email;
    this.name = name;
    this.refreshToken = refreshToken;
    this.refreshTtlSec = refreshTtlSec;
    this.redirectUrl = redirectUrl;
    this.cookieDomain = cookieDomain;
    this.message = message;
  }

  public static AuthCallbackExchangeResult success(
      String sub,
      String email,
      String name,
      String refreshToken,
      int refreshTtlSec,
      String redirectUrl,
      String cookieDomain
  ) {
    return new AuthCallbackExchangeResult(
        AuthProcessStatus.SUCCESS,
        sub,
        email,
        name,
        refreshToken,
        refreshTtlSec,
        redirectUrl,
        cookieDomain,
        null);
  }

  public static AuthCallbackExchangeResult invalidRequest(String message) {
    return new AuthCallbackExchangeResult(
        AuthProcessStatus.INVALID_REQUEST, null, null, null, null, 0, null, null, message);
  }

  public static AuthCallbackExchangeResult rejected(String message) {
    return new AuthCallbackExchangeResult(
        AuthProcessStatus.REJECTED, null, null, null, null, 0, null, null, message);
  }

  public static AuthCallbackExchangeResult failed(String message) {
    return new AuthCallbackExchangeResult(
        AuthProcessStatus.FAILED, null, null, null, null, 0, null, null, message);
  }
}
