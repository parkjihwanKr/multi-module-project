package com.memecommerce.user.port.usecase.general.result;

import com.memecommerce.user.port.usecase.general.common.Outcome;
import lombok.Getter;

@Getter
public final class AuthCallbackExchangeResult {

  private final Outcome outcome;

  // 성공(REDIRECT)일 때만 의미 있음
  private final String sub;
  private final String refreshToken;
  private final int refreshTtlSec;
  private final String redirectUrl;
  private final String cookieDomain; // 쿠키는 app에서 만들 것이므로 domain만 전달

  // 실패일 때 메시지
  private final String message;

  private AuthCallbackExchangeResult(
      Outcome outcome, String sub,
      String refreshToken, int refreshTtlSec,
      String redirectUrl, String cookieDomain, String message) {
    this.outcome = outcome;
    this.sub = sub;
    this.refreshToken = refreshToken;
    this.refreshTtlSec = refreshTtlSec;
    this.redirectUrl = redirectUrl;
    this.cookieDomain = cookieDomain;
    this.message = message;
  }

  public static AuthCallbackExchangeResult redirect(
      String sub,
      String refreshToken,
      int refreshTtlSec,
      String redirectUrl,
      String cookieDomain
  ) {
    return new AuthCallbackExchangeResult(
        Outcome.REDIRECT, sub, refreshToken, refreshTtlSec, redirectUrl, cookieDomain, null);
  }

  public static AuthCallbackExchangeResult badRequest(String message) {
    return new AuthCallbackExchangeResult(Outcome.BAD_REQUEST, null, null, 0, null, null, message);
  }

  public static AuthCallbackExchangeResult forbidden(String message) {
    return new AuthCallbackExchangeResult(Outcome.FORBIDDEN, null, null, 0, null, null, message);
  }
}