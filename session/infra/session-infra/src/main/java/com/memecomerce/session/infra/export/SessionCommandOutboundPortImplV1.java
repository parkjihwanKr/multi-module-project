package com.memecomerce.session.infra.export;

import com.memecommerce.session.domain.entity.Session;
import com.memecommerce.session.domain.entity.SessionType;
import com.memecommerce.session.domain.factory.SessionFactory;
import com.memecommerce.session.port.export.SessionCommandOutboundPortV1;
import com.memecommerce.session.port.repository.SessionRepositoryV1;
import com.memecommerce.session.port.usecase.command.CreateSessionCommand;
import com.memecommerce.session.port.usecase.command.DeleteSessionCommand;
import com.memecommerce.session.port.usecase.command.UpsertSessionCommand;
import com.memecommerce.session.port.usecase.snapshot.SessionSnapshot;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class SessionCommandOutboundPortImplV1 implements SessionCommandOutboundPortV1 {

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
  public SessionSnapshot upsert(UpsertSessionCommand command) {
    Instant now = Instant.now(clock);
    Session updatedSession = Session.Builder.builder()
        .userSub(command.getUserSub())
        .sessionId(command.getSessionId())
        .sessionType(SessionType.from(command.getSessionType()))
        .refreshToken(command.getRefreshToken())
        .ttl(command.getRefreshTtl())
        .createdAt(now)
        .updatedAt(now)
        .expiresAt(now.plusSeconds(command.getRefreshTtl()))
        .build();
    sessionRepository.upsert(updatedSession);
    return SessionSnapshot.from(updatedSession);
  }

  @Override
  public void delete(DeleteSessionCommand command) {
    sessionRepository.revoke(command.getSub(), command.getSessionType());
  }
}
