package com.memecommerce.user.port.auth.logout.usecase.command;

import lombok.Builder;
import lombok.Getter;

@Getter
public class LogoutCommand {
  private final String sessionId;
  private final String refreshToken;

  @Builder
  private LogoutCommand(String sessionId, String refreshToken) {
    this.sessionId = sessionId;
    this.refreshToken = refreshToken;
  }

  public static LogoutCommand of(String sessionId, String refreshToken) {
    return LogoutCommand.builder()
        .sessionId(sessionId)
        .refreshToken(refreshToken)
        .build();
  }
}
