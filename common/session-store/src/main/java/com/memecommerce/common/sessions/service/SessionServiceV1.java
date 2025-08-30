package com.memecommerce.common.sessions.service;

import com.memecommerce.common.sessions.entity.SessionDto;
import com.memecommerce.common.sessions.entity.Session;

public interface SessionServiceV1 {

  SessionDto create(String userSub, String refreshToken, int ttlSec);
  SessionDto rotate(String sessionId, String newRefreshToken, int ttlSec);
  void revokeByUserSub(String userSub);
  Session findByUserSub(String userSub);
}