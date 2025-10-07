package com.memecommerce.common.sessions.service;

import com.memecommerce.common.sessions.constant.SessionConstants;
import com.memecommerce.common.sessions.converter.SessionConverter;
import com.memecommerce.common.sessions.entity.Session;
import com.memecommerce.common.sessions.entity.SessionDto;
import com.memecommerce.common.sessions.repository.SessionRepositoryV1;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class SessionServiceImplV1 implements SessionServiceV1 {

  private final int defaultTtlSec = 86400;
  private final SessionRepositoryV1 sessionRepository;

  // #1 업로드 테스트
  @Override
  public SessionDto create(
      String userSub, String sessionType, String refreshToken, int ttlSec) {
    Instant now = Instant.now();
    int effectiveTtl = (ttlSec > 0 ? ttlSec : defaultTtlSec);
    Instant exp = now.plusSeconds(effectiveTtl);

    Session session = sessionRepository.upsert(
        userSub, sessionType, refreshToken, exp, now);

    // 반환 객체 구성 (필요한 필드만)
    return SessionConverter.toSession(
        session.getSessionId(), sessionType, userSub,
        refreshToken, now, exp);
  }

  // Secret Manager, SSM Paramter Store의 KMS Rotate 기능 추가
  @Override
  public SessionDto rotate(
      String userSub, String newRefreshToken, int ttlSec) {
    // 단일 세션이므로 회전도 같은 upsert
    Instant now = Instant.now();
    Instant exp = now.plusSeconds(ttlSec > 0 ? ttlSec : defaultTtlSec);

    // #2 refresh 과정에서 web/mobile 구분점을 처리할 로직 필요
    Session updatedSession
        = sessionRepository.upsert(
            userSub, SessionConstants.WEB_PREFIX_SESSION_ID, newRefreshToken, exp, now);
    return SessionConverter.toSession(
        updatedSession.getSessionId(), userSub,
        updatedSession.getSessionType(), newRefreshToken, now, exp);
  }

  public SessionDto extendTtl(
      String userSub, String sessionType, String sessionId, int ttlSec) {
    int effectiveTtl = (ttlSec > 0 ? ttlSec : defaultTtlSec);
    Instant now = Instant.now();
    Instant exp = now.plusSeconds(effectiveTtl);

    // 현재 세션 조회(리프레시 토큰 보존을 위해)
    Session current = sessionRepository.get(userSub, sessionType)
        .orElseThrow(() -> new IllegalStateException("session not found for userSub/sessionType"));

    // 세션ID가 기대값과 다르면(직전 요청에서 rotate 된 경우) 호출측에서 다시 갱신 필요
    if (!sessionId.equals(current.getSessionId())) {
      throw new IllegalStateException("sessionId has changed (rotated concurrently)");
    }

    if(sessionType == null || sessionType.isBlank()){
      throw new IllegalStateException("sessionType is null or blank");
    }
    Session updated
        = sessionRepository.updateTtl(userSub, sessionType, sessionId, exp, now);
    return SessionConverter.toSession(
        updated.getSessionId(),
        updated.getSessionType(),
        updated.getUserSub(),
        updated.getRefreshToken(),
        now,
        exp
    );
  }

  public void revoke(String userSub, String sessionType) {
    sessionRepository.delete(userSub, sessionType);
  }

  public Session find(String userSub, String sessionId) {
    return sessionRepository.get(userSub, sessionId).orElseThrow(
        ()-> new RuntimeException("해당 userSub와 일치하는 세션을 찾을 수 없습니다."));
  }

  public Session findById(String sessionId) {
    return sessionRepository.getById(sessionId).orElseThrow(
        ()-> new RuntimeException("해당 sessionId와 일치하는 세션을 찾을 수 없습니다."));
  }
}
