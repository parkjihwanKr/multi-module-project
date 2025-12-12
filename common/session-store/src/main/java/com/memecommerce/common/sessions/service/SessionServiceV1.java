package com.memecommerce.common.sessions.service;

import com.memecommerce.common.sessions.entity.Session;
import com.memecommerce.common.sessions.entity.SessionDto;

public interface SessionServiceV1 {

  SessionDto create(String userSub, String sessionType, String refreshToken, int ttlSec);
  SessionDto rotate(String userSub, String newRefreshToken, int ttlSec);
  SessionDto extendTtl(
      String userSub, String sessionType, String sessionId, int ttlSec);
  void revoke(String userSub, String sessionType);
  Session find(String userSub, String sessionType);
  Session findById(String sessionId);
}