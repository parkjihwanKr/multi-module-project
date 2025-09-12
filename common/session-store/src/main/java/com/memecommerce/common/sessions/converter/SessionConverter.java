package com.memecommerce.common.sessions.converter;

import com.memecommerce.common.sessions.entity.SessionDto;
import java.time.Instant;

public class SessionConverter {
  public static SessionDto toSession(
      String sessionId, String userSub, String refreshToken){
    return SessionDto.builder()
        .sessionId(sessionId)
        .userSub(userSub)
        .refreshToken(refreshToken)
        .build();
  }

  public static SessionDto toSession(
      String sessionId, String userSub, String sessionType,
      String refreshToken, Instant createdAt, Instant expiredAt){
    return SessionDto.builder()
        .sessionId(sessionId)
        .sessionType(sessionType)
        .userSub(userSub)
        .refreshToken(refreshToken)
        .createdAt(createdAt)
        .expiresAt(expiredAt)
        .build();
  }
}
