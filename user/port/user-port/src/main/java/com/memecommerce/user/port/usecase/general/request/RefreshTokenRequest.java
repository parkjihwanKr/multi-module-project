package com.memecommerce.user.port.usecase.general.request;

import lombok.Builder;
import lombok.Getter;

@Getter
public class RefreshTokenRequest {

  private final String sessionId;
  private final String sessionType;
  private final String refreshToken;

  @Builder
  private RefreshTokenRequest(
      String sessionId, String sessionType, String refreshToken){
    this.sessionId = sessionId;
    this.sessionType = sessionType;
    this.refreshToken = refreshToken;
  }

  public static RefreshTokenRequest of(
      String sessionId, String sessionType, String refreshToken){
    return RefreshTokenRequest.builder()
        .sessionId(sessionId)
        .sessionType(sessionType)
        .refreshToken(refreshToken)
        .build();
  }
}
