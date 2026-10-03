package com.memecommerce.session.port.usecase.snapshot;

import com.memecommerce.session.domain.exception.SessionCustomException;
import com.memecommerce.session.domain.exception.SessionExceptionCode;
import java.time.Instant;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public final class SessionAuthorizationSnapshot {
  private final String sub;
  private final String role;
  private final String pubId;
  private final String nickname;
  private final String sessionType;
  private final Instant expiresAt;

  private SessionAuthorizationSnapshot(
      String sub, String role, String pubId, String nickname, String sessionType, Instant expiresAt) {
    this.sub = requireNonBlank("sub", sub);
    this.role = requireNonBlank("role", role);
    this.pubId = requireNonBlank("pubId", pubId);
    this.nickname = requireNonBlank("nickname", nickname);
    this.sessionType = requireNonBlank("sessionType", sessionType);
    if (expiresAt == null) {
      throw new SessionCustomException(SessionExceptionCode.INVALID_STORED_SESSION, "expiresAt");
    }
    this.expiresAt = expiresAt;
  }

  private static String requireNonBlank(String fieldName, String value) {
    if (value == null || value.isBlank()) {
      throw new SessionCustomException(SessionExceptionCode.INVALID_STORED_SESSION, fieldName);
    }
    return value;
  }
}
