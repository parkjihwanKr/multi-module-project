package com.memecommerce.session.domain.factory;

import com.memecommerce.session.domain.entity.Session;
import com.memecommerce.session.domain.entity.SessionType;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

public class SessionFactory {
  public SessionFactory(){}

  // cookie를 되돌려 줄 때, sessionId가 확정되어서 나옴
  public Session of(String sub, String refreshToken, long refreshTtl, Instant now){
    /**
     *   private final String sessionType; // SK
     *   private final String sessionId;   // GSI (sessionId-index)
     *   private final String refreshToken;
     *   */
    Instant day = now.plus(Duration.ofDays(1));
    return Session.Builder.builder()
        .userSub(sub)
        .sessionId(generateId())
        .sessionType(SessionType.WEB)
        .refreshToken(refreshToken)
        .ttl(refreshTtl)
        .createdAt(now)
        .updatedAt(now)
        .expiresAt(day)
        .build();
  }

  private String generateId(){
    return UUID.randomUUID().toString();
  }
}
