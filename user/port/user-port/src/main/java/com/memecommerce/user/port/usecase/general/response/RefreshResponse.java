package com.memecommerce.user.port.usecase.general.response;

import com.memecommerce.user.port.usecase.general.common.Outcome;
import java.util.List;
import java.util.Map;
import lombok.Builder;
import lombok.Getter;

@Getter
public class RefreshResponse {

  private final String outcome;
  private final String message;
  private final Map<String, String> headers;
  private final List<String> cookies;
  private final String sessionId;

  @Builder
  private RefreshResponse(
      Outcome outcome, String message, Map<String, String> headers,
      List<String> cookies, String sessionId){
    this.outcome = outcome.getCode();
    this.message = message;
    this.headers = headers;
    this.cookies = cookies;
    this.sessionId = sessionId;
  }

  public static RefreshResponse success(
      Outcome outcome, String message, Map<String, String> headers,
      List<String> cookies, String sessionId){
    return RefreshResponse.builder()
        .outcome(outcome)
        .message(message)
        .headers(headers)
        .cookies(cookies)
        .sessionId(sessionId)
        .build();
  }
}
