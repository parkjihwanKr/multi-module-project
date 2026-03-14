package com.memecommerce.session.port.usecase.snapshot;

import com.memecommerce.session.domain.entity.Session;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class SessionSnapshot {
  private final String userSub;
  private final String sessionId;
  private final String refreshToken;
  private final long refreshTtl;
  public static SessionSnapshot from(Session session){
    return SessionSnapshot.builder()
        .userSub(session.getUserSub())
        .sessionId(session.getSessionId())
        .refreshToken(session.getRefreshToken())
        .refreshTtl(session.getExpiresAt().toEpochMilli())
        .build();
  }
}
