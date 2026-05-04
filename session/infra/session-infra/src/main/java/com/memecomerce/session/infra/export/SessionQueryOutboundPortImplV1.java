package com.memecomerce.session.infra.export;

import com.memecommerce.session.domain.entity.Session;
import com.memecommerce.session.domain.exception.SessionCustomException;
import com.memecommerce.session.domain.exception.SessionExceptionCode;
import com.memecommerce.session.domain.factory.SessionFactory;
import com.memecommerce.session.port.export.SessionQueryOutboundPortV1;
import com.memecommerce.session.port.repository.SessionRepositoryV1;
import com.memecommerce.session.port.usecase.command.CreateSessionCommand;
import com.memecommerce.session.port.usecase.command.DeleteSessionCommand;
import com.memecommerce.session.port.usecase.query.GetSessionQuery;
import com.memecommerce.session.port.usecase.command.UpsertSessionCommand;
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
  public SessionSnapshot save(CreateSessionCommand command) {
    Instant now = Instant.now(clock);
    Session session = sessionFactory.of(
        command.getSub(), command.getRefreshToken(), command.getRefreshTtlSec(), now);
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
  public SessionSnapshot upsert(UpsertSessionCommand command) {
    Instant now = Instant.now(clock);
    Session updatedSession = sessionFactory.of(
        command.getUserSub(), command.getRefreshToken(), command.getRefreshTtl(), now);
    sessionRepository.upsert(updatedSession);
    return SessionSnapshot.from(updatedSession);
  }

  @Override
  public void delete(DeleteSessionCommand command) {
    sessionRepository.revoke(command.getSub(), command.getSessionType());
  }
}
