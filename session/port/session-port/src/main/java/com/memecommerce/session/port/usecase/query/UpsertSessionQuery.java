package com.memecommerce.session.port.usecase.query;

import lombok.Builder;
import lombok.Getter;

@Getter
public class UpsertSessionQuery {
  private final String sessionId;
  private final String sessionType;
  private final String userSub;
  private final String refreshToken;
  private final long refreshTtl;

  @Builder
  private UpsertSessionQuery(
      String sessionId, String sessionType, String userSub, String refreshToken, long refreshTtl){
    this.sessionId = sessionId;
    this.sessionType = sessionType;
    this.userSub = userSub;
    this.refreshToken = refreshToken;
    this.refreshTtl = refreshTtl;
  }

  public static UpsertSessionQuery of(
      String sessionId, String sessionType, String userSub, String refreshToken, long refreshTtl){
    return UpsertSessionQuery.builder()
        .sessionId(sessionId)
        .sessionType(sessionType)
        .userSub(userSub)
        .refreshToken(refreshToken)
        .refreshTtl(refreshTtl)
        .build();
  }
}
