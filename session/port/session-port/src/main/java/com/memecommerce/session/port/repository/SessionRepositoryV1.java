package com.memecommerce.session.port.repository;

import com.memecommerce.session.domain.entity.Session;
import com.memecommerce.session.port.usecase.snapshot.SessionAuthorizationSnapshot;
import java.time.Instant;
import java.util.Optional;

public interface SessionRepositoryV1 {
  void create(Session session);
  void upsert(Session session);
  void revoke(String userSub, String sessionType);
  Optional<Session> findById(String sessionId);
  Optional<SessionAuthorizationSnapshot> findAuthorizationById(String sessionId);
}
