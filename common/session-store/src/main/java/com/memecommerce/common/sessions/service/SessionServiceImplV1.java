package com.memecommerce.common.sessions.service;

import com.memecommerce.common.sessions.constant.SessionConstants;
import com.memecommerce.common.sessions.converter.SessionConverter;
import com.memecommerce.common.sessions.entity.SessionDto;
import com.memecommerce.common.sessions.entity.Session;
import com.memecommerce.common.sessions.repository.SessionRepositoryV1;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class SessionServiceImplV1 implements SessionServiceV1 {

  private final int defaultTtlSec = 86400;
  private final SessionRepositoryV1 sessionRepository;

  // #1 업로드 테스트
  @Override
  public SessionDto create(String userSub, String sessionId, String refreshToken, int ttlSec) {
    Instant now = Instant.now();
    int effectiveTtl = (ttlSec > 0 ? ttlSec : defaultTtlSec);
    Instant exp = now.plusSeconds(effectiveTtl);

    sessionRepository.upsert(userSub, sessionId, refreshToken, exp, now);

    // 반환 객체 구성 (필요한 필드만)
    return SessionConverter.toSession(
        SessionConstants.CURRENT_SESSION_ID, userSub, refreshToken, now, exp);
  }

  // Secret Manager, SSM Paramter Store의 KMS Rotate 기능 추가
  @Override
  public SessionDto rotate(
      String userSub, String newRefreshToken, int ttlSec) {
    // 단일 세션이므로 회전도 같은 upsert
    String newSessionId = UUID.randomUUID().toString();
    Instant now = Instant.now();
    Instant exp = now.plusSeconds(ttlSec > 0 ? ttlSec : defaultTtlSec);

    sessionRepository.upsert(userSub, newSessionId, newRefreshToken, exp, now);
    return SessionConverter.toSession(newSessionId, userSub, newRefreshToken, now, exp);
  }

  public void revoke(String userSub, String sessionId) {
    sessionRepository.delete(userSub, sessionId);
  }

  public Session find(String userSub, String sessionId) {
    return sessionRepository.get(userSub, sessionId).orElseThrow(
        ()-> new RuntimeException("해당 userSub와 일치하는 세션을 찾을 수 없습니다."));
  }
}
