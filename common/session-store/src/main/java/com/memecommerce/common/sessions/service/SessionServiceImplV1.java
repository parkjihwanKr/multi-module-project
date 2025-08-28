package com.memecommerce.common.sessions.service;

import com.memecommerce.common.sessions.constant.SessionConstants;
import com.memecommerce.common.sessions.converter.SessionConverter;
import com.memecommerce.common.sessions.entity.Session;
import com.memecommerce.common.sessions.repository.SessionRepositoryV1;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

@RequiredArgsConstructor
public class SessionServiceImplV1 implements SessionServiceV1 {

  private final int defaultTtlSec = 86400;
  private final SessionRepositoryV1 sessionRepository;

  // #1 업로드 테스트
  @Override
  public Session create(String userSub, String refreshToken, int ttlSec) {
    String sessionId = UUID.randomUUID().toString();
    Instant now = Instant.now();
    int effectiveTtl = (ttlSec > 0 ? ttlSec : defaultTtlSec);
    Instant exp = now.plusSeconds(effectiveTtl);

    sessionRepository.upsertByUserSub(userSub, sessionId, refreshToken, exp, now);

    // 반환 객체 구성 (필요한 필드만)
    return SessionConverter.toSession(sessionId, userSub, refreshToken, now, exp);
  }

  // Secret Manager, SSM Paramter Store의 KMS Rotate 기능 추가
  @Override
  public Session rotate(String userSub, String newRefreshToken, int ttlSec) {
    // 단일 세션이므로 회전도 같은 upsert
    String newSessionId = UUID.randomUUID().toString(); // 또는 동일 sessionId 유지 정책
    Instant now = Instant.now();
    Instant exp = now.plusSeconds(ttlSec > 0 ? ttlSec : defaultTtlSec);

    sessionRepository.upsertByUserSub(userSub, newSessionId, newRefreshToken, exp, now);
    return SessionConverter.toSession(newSessionId, userSub, newRefreshToken, now, exp);
  }

  public void revokeByUserSub(String userSub) {
    sessionRepository.deleteByUserSub(userSub);
  }

  public Optional<Session> findByUserSub(String userSub) {
    var res = sessionRepository.getByUserSub(userSub);
    if (!res.hasItem() || res.item().isEmpty()) return Optional.empty();

    Map<String, AttributeValue> item = res.item();
    String sessionId = item.get(SessionConstants.SESSION_ID).s();
    String refresh   = item.get(SessionConstants.REFRESH_TOKEN).s();
    Instant created  = Instant.ofEpochSecond(Long.parseLong(item.get(SessionConstants.CREATED_AT).n()));
    Instant exp      = Instant.ofEpochSecond(Long.parseLong(item.get(SessionConstants.EXPIRES_AT).n()));

    return Optional.of(SessionConverter.toSession(sessionId, userSub, refresh, created, exp));
  }
}
