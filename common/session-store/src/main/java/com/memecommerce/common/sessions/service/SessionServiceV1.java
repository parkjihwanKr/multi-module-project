package com.memecommerce.common.sessions.service;

import com.memecommerce.common.sessions.entity.SessionDto;
import com.memecommerce.common.sessions.entity.Session;

public interface SessionServiceV1 {

  SessionDto create(String userSub, String sessionId, String refreshToken, int ttlSec);
  SessionDto rotate(String userSub, String newRefreshToken, int ttlSec);
  void revoke(String userSub, String sessionId);
  Session find(String userSub, String sessionId);
}