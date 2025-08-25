package com.memecommerce.global.sessions.service;

import com.memecommerce.global.sessions.entity.Session;
import java.util.Optional;

public interface SessionStoreServiceV1 {

  Session create(String userSub, String refreshToken, int ttlSec);
  Session rotate(String sessionId, String newRefreshToken, int ttlSec);
  void revoke(String sessionId);
  Optional<Session> findById(String sessionId);
}