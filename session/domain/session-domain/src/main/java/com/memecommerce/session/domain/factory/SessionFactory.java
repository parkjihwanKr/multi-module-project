package com.memecommerce.session.domain.factory;

import com.memecommerce.session.domain.entity.Session;
import com.memecommerce.session.domain.entity.SessionType;
import com.memecommerce.session.domain.exception.SessionCustomException;
import com.memecommerce.session.domain.exception.SessionExceptionCode;
import java.time.DateTimeException;
import java.time.Instant;
import java.security.SecureRandom;
import java.util.Base64;

public class SessionFactory {
  private static final SecureRandom SECURE_RANDOM = new SecureRandom();
  private static final Base64.Encoder BASE64_URL = Base64.getUrlEncoder().withoutPadding();
  private static final int SESSION_TOKEN_BYTES = 32;

  public SessionFactory(){}

  // cookie를 되돌려 줄 때, sessionId가 확정되어서 나옴
  public Session of(
      String sub, String refreshToken, String role, String pubId, String nickname,
      long refreshTtl, Instant now){
    /**
     *   private final String sessionType; // SK
     *   private final String sessionId;   // GSI (sessionId-index)
     *   private final String refreshToken;
     *   */
    requireNonBlank(sub, "sub");
    requireNonBlank(refreshToken, "refreshToken");
    requireNonBlank(role, "role");
    requireNonBlank(pubId, "pubId");
    requireNonBlank(nickname, "nickname");
    if (now == null) {
      throw new SessionCustomException(SessionExceptionCode.REQUIRED_FIELD, "now");
    }
    if (refreshTtl <= 0) {
      throw new SessionCustomException(SessionExceptionCode.INVALID_REFRESH_TTL);
    }

    final Instant expiresAt;
    try {
      expiresAt = now.plusSeconds(refreshTtl);
    } catch (DateTimeException | ArithmeticException e) {
      throw new SessionCustomException(SessionExceptionCode.INVALID_REFRESH_TTL, e);
    }
    return Session.builder()
        .userSub(sub)
        .sessionId(generateId())
        .sessionType(SessionType.WEB)
        .refreshToken(refreshToken)
        .role(role)
        .pubId(pubId)
        .nickname(nickname)
        .ttl(refreshTtl)
        .createdAt(now)
        .updatedAt(now)
        .expiresAt(expiresAt)
        .build();
  }

  public Session rotate(
      String sub, String refreshToken, String role, String pubId, String nickname,
      long refreshTtl, Instant now) {
    return of(sub, refreshToken, role, pubId, nickname, refreshTtl, now);
  }

  private String generateId(){
    byte[] token = new byte[SESSION_TOKEN_BYTES];
    SECURE_RANDOM.nextBytes(token);
    return BASE64_URL.encodeToString(token);
  }

  private static void requireNonBlank(String value, String fieldName) {
    if (value == null || value.isBlank()) {
      throw new SessionCustomException(SessionExceptionCode.REQUIRED_FIELD, fieldName);
    }
  }
}
