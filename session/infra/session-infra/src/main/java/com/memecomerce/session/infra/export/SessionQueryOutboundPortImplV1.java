package com.memecomerce.session.infra.export;

import com.memecommerce.session.domain.entity.Session;
import com.memecommerce.session.domain.entity.SessionType;
import com.memecommerce.session.domain.exception.SessionCustomException;
import com.memecommerce.session.domain.exception.SessionExceptionCode;
import com.memecommerce.session.port.export.SessionQueryOutboundPortV1;
import com.memecommerce.session.port.repository.SessionRepositoryV1;
import com.memecommerce.session.port.usecase.query.GetSessionQuery;
import com.memecommerce.session.port.usecase.snapshot.SessionAuthorizationSnapshot;
import com.memecommerce.session.port.usecase.snapshot.SessionSnapshot;
public class SessionQueryOutboundPortImplV1 implements SessionQueryOutboundPortV1 {

  private final SessionRepositoryV1 sessionRepository;

  public SessionQueryOutboundPortImplV1(SessionRepositoryV1 sessionRepository) {
    if (sessionRepository == null) {
      throw new SessionCustomException(
          SessionExceptionCode.INFRA_COMPONENT_REQUIRED, "sessionRepository");
    }
    this.sessionRepository = sessionRepository;
  }

  @Override
  public SessionSnapshot findById(GetSessionQuery query) {
    if (query == null) {
      throw new SessionCustomException(SessionExceptionCode.REQUIRED_FIELD, "query");
    }
    Session session = sessionRepository.findById(query.getSessionId()).orElseThrow(
        ()-> new SessionCustomException(SessionExceptionCode.NOT_FOUND));
    if (!session.getSessionType().equals(SessionType.from(query.getSessionType())))
      throw new SessionCustomException(SessionExceptionCode.SESSION_TYPE_MISMATCH);
    return SessionSnapshot.from(session);
  }

  @Override
  public SessionAuthorizationSnapshot findAuthorizationById(GetSessionQuery query) {
    if (query == null) {
      throw new SessionCustomException(SessionExceptionCode.REQUIRED_FIELD, "query");
    }
    SessionAuthorizationSnapshot session =
        sessionRepository.findAuthorizationById(query.getSessionId()).orElseThrow(
            () -> new SessionCustomException(SessionExceptionCode.NOT_FOUND));
    if (!session.getSessionType().equals(SessionType.from(query.getSessionType()).getCode())) {
      throw new SessionCustomException(SessionExceptionCode.SESSION_TYPE_MISMATCH);
    }
    return session;
  }
}
