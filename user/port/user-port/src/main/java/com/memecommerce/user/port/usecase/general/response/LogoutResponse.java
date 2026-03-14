package com.memecommerce.user.port.usecase.general.response;

import com.memecommerce.user.port.usecase.general.common.Outcome;
import java.util.List;
import java.util.Map;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class LogoutResponse {

  private final Outcome outcome;
  private final String message;
  private final Map<String, String> headers;
  private final List<String> cookies;

  @Builder
  private LogoutResponse(
      Outcome outcome, Map<String, String> headers,
      List<String> cookies, String message) {
    this.outcome = outcome;
    this.headers = headers == null ? Map.of() : headers;
    this.cookies = cookies == null ? List.of() : cookies;
    this.message = message;
  }

  public static LogoutResponse success(
      Outcome outcome, String message,
      Map<String, String> headers,
      List<String> cookies) {
    return LogoutResponse.builder()
        .outcome(outcome)
        .message(message)
        .headers(headers)
        .cookies(cookies)
        .build();
  }
}