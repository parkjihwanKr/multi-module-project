package com.memecomerce.session.infra.export;

import com.memecommerce.session.domain.entity.Session;
import com.memecommerce.session.domain.exception.SessionCustomException;
import com.memecommerce.session.domain.exception.SessionExceptionCode;
import com.memecommerce.session.domain.factory.SessionFactory;
import com.memecommerce.session.port.export.SessionQueryOutboundPortV1;
import com.memecommerce.session.port.repository.SessionRepositoryV1;
import com.memecommerce.session.port.usecase.query.CreateSessionQuery;
import com.memecommerce.session.port.usecase.query.DeleteSessionQuery;
import com.memecommerce.session.port.usecase.query.GetSessionQuery;
import com.memecommerce.session.port.usecase.query.UpsertSessionQuery;
import com.memecommerce.session.port.usecase.snapshot.SessionSnapshot;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class SessionQueryOutboundPortImplV1 implements SessionQueryOutboundPortV1 {

  private final Clock clock;
  private final SessionFactory sessionFactory;
  private final SessionRepositoryV1 sessionRepository;

  @Override
  public SessionSnapshot save(CreateSessionQuery query) {
    Instant now = Instant.now(clock);
    Session session = sessionFactory.of(
        query.getSub(), query.getRefreshToken(), query.getRefreshTtlSec(), now);
    sessionRepository.create(session);
    return SessionSnapshot.from(session);
  }

  @Override
  public SessionSnapshot findById(GetSessionQuery query) {
    Session session = sessionRepository.findById(query.getSessionId()).orElseThrow(
        ()-> new SessionCustomException(SessionExceptionCode.NOT_FOUND));
    return SessionSnapshot.from(session);
  }

  @Override
  public SessionSnapshot upsert(UpsertSessionQuery query) {
    Instant now = Instant.now(clock);
    Session updatedSession = sessionFactory.of(
        query.getUserSub(), query.getRefreshToken(), query.getRefreshTtl(), now);
    sessionRepository.upsert(updatedSession);
    return SessionSnapshot.from(updatedSession);
  }

  @Override
  public void delete(DeleteSessionQuery query) {
    sessionRepository.revoke(query.getSub(), query.getSessionType());
  }
}
