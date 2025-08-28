package com.memecommerce.common.sessions.service;

import com.memecommerce.common.sessions.entity.Session;
import java.util.Optional;

public interface SessionServiceV1 {

  Session create(String userSub, String refreshToken, int ttlSec);
  Session rotate(String sessionId, String newRefreshToken, int ttlSec);
  void revokeByUserSub(String userSub);
  Optional<Session> findByUserSub(String userSub);
}