package com.memecommerce.user.port.usecase.general.response;

import com.memecommerce.user.port.usecase.general.common.Outcome;
import java.util.List;
import java.util.Map;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class AuthCallbackResponse {

  private final Outcome outcome;
  private final String redirectUrl;          // REDIRECT일 때
  private final Map<String, String> headers; // "Pragma"/"Cache-Control" 같은 것
  private final List<String> cookies;        // Set-Cookie 값들
  private final String message;              // 에러 메시지

  @Builder
  private AuthCallbackResponse(
      Outcome outcome, String redirectUrl, Map<String, String> headers,
      List<String> cookies, String message) {
    this.outcome = outcome;
    this.redirectUrl = redirectUrl;
    this.headers = headers == null ? Map.of() : headers;
    this.cookies = cookies == null ? List.of() : cookies;
    this.message = message;
  }

  public static AuthCallbackResponse redirect(String redirectUrl, Map<String, String> headers, List<String> cookies) {
    return new AuthCallbackResponse(Outcome.REDIRECT, redirectUrl, headers, cookies, null);
  }

  public static AuthCallbackResponse badRequest(String message) {
    return new AuthCallbackResponse(Outcome.BAD_REQUEST, null, Map.of(), List.of(), message);
  }

  public static AuthCallbackResponse forbidden(String message) {
    return new AuthCallbackResponse(Outcome.FORBIDDEN, null, Map.of(), List.of(), message);
  }
}