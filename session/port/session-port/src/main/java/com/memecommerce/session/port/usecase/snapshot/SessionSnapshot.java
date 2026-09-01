package com.memecommerce.session.port.usecase.snapshot;

import com.memecommerce.session.domain.entity.Session;
import com.memecommerce.session.domain.exception.SessionCustomException;
import com.memecommerce.session.domain.exception.SessionExceptionCode;
import java.time.Instant;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class SessionSnapshot {
  private final String userSub;
  private final String sessionId;
  private final String refreshToken;
  private final Instant expiresAt;
  public static SessionSnapshot from(Session session){
    if (session == null) {
      throw new SessionCustomException(SessionExceptionCode.REQUIRED_FIELD, "session");
    }
    if (session.getExpiresAt() == null) {
      throw new SessionCustomException(
          SessionExceptionCode.INVALID_STORED_SESSION, "expiresAt");
    }
    return SessionSnapshot.builder()
        .userSub(session.getUserSub())
        .sessionId(session.getSessionId())
        .refreshToken(session.getRefreshToken())
        .expiresAt(session.getExpiresAt())
        .build();
  }
}
