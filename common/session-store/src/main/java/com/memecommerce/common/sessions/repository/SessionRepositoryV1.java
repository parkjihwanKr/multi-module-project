package com.memecommerce.common.sessions.repository;

import com.memecommerce.common.sessions.entity.Session;
import java.time.Instant;
import java.util.Optional;

public interface SessionRepositoryV1 {
  Optional<Session> get(String userSub, String sessionType);
  Session upsert(String userSub, String sessionType, String refreshToken, Instant expiresAt, Instant now);
  Session updateTtl(
      String userSub, String sessionType, String expectedSessionId,
      Instant newExpiresAt, Instant now);
  void delete(String userSub, String sessionType);
  Optional<Session> getById(String sessionId);
}
