package com.memecomerce.session.infra.export;

import com.memecommerce.session.domain.entity.Session;
import com.memecommerce.session.domain.factory.SessionFactory;
import com.memecommerce.session.domain.exception.SessionCustomException;
import com.memecommerce.session.domain.exception.SessionExceptionCode;
import com.memecommerce.session.port.export.SessionCommandOutboundPortV1;
import com.memecommerce.session.port.repository.SessionRepositoryV1;
import com.memecommerce.session.port.usecase.command.CreateSessionCommand;
import com.memecommerce.session.port.usecase.command.DeleteSessionCommand;
import com.memecommerce.session.port.usecase.command.UpsertSessionCommand;
import com.memecommerce.session.port.usecase.snapshot.SessionSnapshot;
import java.time.Clock;
import java.time.Instant;
public class SessionCommandOutboundPortImplV1 implements SessionCommandOutboundPortV1 {
  private final Clock clock;
  private final SessionFactory sessionFactory;
  private final SessionRepositoryV1 sessionRepository;

  public SessionCommandOutboundPortImplV1(
      Clock clock, SessionFactory sessionFactory, SessionRepositoryV1 sessionRepository) {
    this.clock = requireComponent(clock, "clock");
    this.sessionFactory = requireComponent(sessionFactory, "sessionFactory");
    this.sessionRepository = requireComponent(sessionRepository, "sessionRepository");
  }

  @Override
  public SessionSnapshot save(CreateSessionCommand query) {
    requireInput(query, "query");
    Instant now = Instant.now(clock);
    Session session = sessionFactory.of(
        query.getSub(), query.getRefreshToken(), "USER", "legacy", "legacy",
        query.getRefreshTtlSec(), now);
    sessionRepository.create(session);
    return SessionSnapshot.from(session);
  }

  @Override
  public SessionSnapshot upsert(UpsertSessionCommand query) {
    requireInput(query, "query");
    Instant now = Instant.now(clock);
    Session updatedSession = sessionFactory.rotate(
        query.getUserSub(), query.getRefreshToken(), query.getRole(), query.getPubId(),
        query.getNickname(), query.getRefreshTtl(), now);
    sessionRepository.upsert(updatedSession);
    return SessionSnapshot.from(updatedSession);
  }

  @Override
  public void delete(DeleteSessionCommand query) {
    requireInput(query, "query");
    sessionRepository.revoke(query.getSub(), query.getSessionType());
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
