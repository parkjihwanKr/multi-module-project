package com.memecommerce.user.port.auth.refresh.usecase.command;

import lombok.Builder;
import lombok.Getter;

@Getter
public class RefreshTokenCommand {
  private final String sessionId;
  private final String sessionType;
  private final String refreshToken;

  @Builder
  private RefreshTokenCommand(String sessionId, String sessionType, String refreshToken) {
    this.sessionId = sessionId;
    this.sessionType = sessionType;
    this.refreshToken = refreshToken;
  }

  public static RefreshTokenCommand of(
      String sessionId, String sessionType, String refreshToken) {
    return RefreshTokenCommand.builder()
        .sessionId(sessionId)
        .sessionType(sessionType)
        .refreshToken(refreshToken)
        .build();
  }
}
