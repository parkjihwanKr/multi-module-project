package com.memecommerce.common.sessions.converter;

import com.memecommerce.common.sessions.entity.Session;
import java.time.Instant;

public class SessionConverter {
  public static Session toSession(
      String sessionId, String userSub, String refreshToken){
    return Session.builder()
        .sessionId(sessionId)
        .userSub(userSub)
        .refreshToken(refreshToken)
        .build();
  }

  public static Session toSession(
      String sessionId, String userSub, String refreshToken,
      Instant createdAt, Instant expiredAt){
    return Session.builder()
        .sessionId(sessionId)
        .userSub(userSub)
        .refreshToken(refreshToken)
        .createdAt(createdAt)
        .expiresAt(expiredAt)
        .build();
  }
}
