package com.memecommerce.common.sessions.repository;

import com.memecommerce.common.sessions.entity.Session;
import java.time.Instant;
import java.util.Optional;

public interface SessionRepositoryV1 {
  Optional<Session> get(String userSub, String sessionId);
  void upsert(String userSub, String sessionId, String refreshToken, Instant expiresAt, Instant now);
  void delete(String userSub, String sessionId);
}
