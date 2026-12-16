package com.memecomerce.session.infra.export;

import com.memecommerce.session.domain.entity.Session;
import com.memecommerce.session.domain.exception.SessionCustomException;
import com.memecommerce.session.domain.exception.SessionExceptionCode;
import com.memecommerce.session.domain.factory.SessionFactory;
import com.memecommerce.session.port.export.SessionOutboundPortV1;
import com.memecommerce.session.port.repository.SessionRepositoryV1;
import com.memecommerce.session.port.usecase.command.CreateSessionCommand;
import com.memecommerce.session.port.usecase.snapshot.SessionSnapshot;
import java.time.Clock;
import java.time.Instant;

@Deprecated
public class SessionOutboundPortImplV1 implements SessionOutboundPortV1 {

  private final Clock clock;
  private final SessionFactory sessionFactory;
  private final SessionRepositoryV1 sessionRepository;

  public SessionOutboundPortImplV1(
      Clock clock, SessionFactory sessionFactory, SessionRepositoryV1 sessionRepository) {
    this.clock = requireComponent(clock, "clock");
    this.sessionFactory = requireComponent(sessionFactory, "sessionFactory");
    this.sessionRepository = requireComponent(sessionRepository, "sessionRepository");
  }

  @Override
  public SessionSnapshot save(CreateSessionCommand command) {
    requireInput(command, "command");
    Instant now = Instant.now(clock);
    Session session = sessionFactory.of(
        command.getSub(), command.getRefreshToken(), "USER", "legacy", "legacy",
        command.getRefreshTtlSec(), now);
    sessionRepository.create(session);
    return SessionSnapshot.from(session);
  }

  @Override
  public SessionSnapshot refresh(String sessionId) {
    // 1) 현재 시간 기록
    Instant now = Instant.now(clock);

    // 2) sessionId 검증
    validField(sessionId, "sessionId");

    // 3) jwt를 확인해봐서 만료된 세션만 리프레시 적용
    Session oldSession = sessionRepository.findById(sessionId).orElseThrow(
        ()-> new SessionCustomException(SessionExceptionCode.NOT_FOUND));

    // 5) 만료된 토큰을 리프레시
    // Session refreshSession = sessionRepository.refresh(
    //    oldSession.getUserSub(), oldSession.getSessionType(), now);

    // 6) 새롭게 리프레시된 세션을 반환
    // return SessionSnapshot.from(refreshSession);
    return null;
  }

  @Override
  public SessionSnapshot findById(String sessionId, String sessionType){
    // 1) 검증
    validField(sessionId, "sessionId");
    validField(sessionType, "sessionType");

    // 2) 세션 조회
    Session session = sessionRepository.findById(sessionId)
        .orElseThrow(()-> new SessionCustomException(SessionExceptionCode.NOT_FOUND));

    // 3) 웹/모바일 환경에 SessionType이 일치하게 접근했는지?
    if (!session.getSessionType().equals(sessionType))
      throw new SessionCustomException(SessionExceptionCode.SESSION_TYPE_MISMATCH);

    // 4) 반환
    return SessionSnapshot.from(session);
  }

  @Override
  public void revoke(String userSub, String sessionType){
    sessionRepository.revoke(userSub, sessionType);
  }

  private void validField(String field, String fieldName){
    if (field == null || field.isBlank())
      throw new SessionCustomException(SessionExceptionCode.REQUIRED_FIELD, fieldName);
  }

  private static <T> T requireComponent(T value, String name) {
    if (value == null) {
      throw new SessionCustomException(SessionExceptionCode.INFRA_COMPONENT_REQUIRED, name);
    }
    return value;
  }

  private static void requireInput(Object value, String name) {
    if (value == null) {
      throw new SessionCustomException(SessionExceptionCode.REQUIRED_FIELD, name);
    }
  }
}
