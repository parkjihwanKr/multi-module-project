package com.memecomerce.session.infra.export;

import com.memecommerce.session.domain.entity.Session;
import com.memecommerce.session.domain.entity.SessionType;
import com.memecommerce.session.domain.exception.SessionCustomException;
import com.memecommerce.session.domain.exception.SessionExceptionCode;
import com.memecommerce.session.port.export.SessionQueryOutboundPortV1;
import com.memecommerce.session.port.repository.SessionRepositoryV1;
import com.memecommerce.session.port.usecase.query.GetSessionQuery;
import com.memecommerce.session.port.usecase.snapshot.SessionSnapshot;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class SessionQueryOutboundPortImplV1 implements SessionQueryOutboundPortV1 {

  private final SessionRepositoryV1 sessionRepository;

  @Override
  public SessionSnapshot findById(GetSessionQuery query) {
    Session session = sessionRepository.findById(query.getSessionId()).orElseThrow(
        ()-> new SessionCustomException(SessionExceptionCode.NOT_FOUND));
    if (!session.getSessionType().equals(SessionType.from(query.getSessionType())))
      throw new SessionCustomException(SessionExceptionCode.NOT_MATCHED_SESSION_TYPE);
    return SessionSnapshot.from(session);
  }
}
