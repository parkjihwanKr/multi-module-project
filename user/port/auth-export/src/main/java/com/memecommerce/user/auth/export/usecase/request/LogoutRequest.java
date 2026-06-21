package com.memecommerce.user.auth.export.usecase.request;

import lombok.Builder;
import lombok.Getter;

@Getter
public class LogoutRequest {
  private final String sessionId;
  private final String refreshToken;

  @Builder
  private LogoutRequest(String sessionId, String refreshToken) {
    this.sessionId = sessionId;
    this.refreshToken = refreshToken;
  }

  public static LogoutRequest of(String sessionId, String refreshToken) {
    return LogoutRequest.builder()
        .sessionId(sessionId)
        .refreshToken(refreshToken)
        .build();
  }
}
