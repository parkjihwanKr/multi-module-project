package com.memecommerce.global.sessions;

import java.util.Optional;

public interface SessionStoreV1 {

  Session create(String userSub, String refreshToken, int ttlSec);
  Session rotate(String sessionId, String newRefreshToken, int ttlSec);
  void revoke(String sessionId);
  Optional<Session> findById(String sessionId);

  static SessionStoreV1 defaultClient() {
    return new SessionStoreImplV1();
  }
}