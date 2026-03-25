package com.memecommerce.session.port.export;

import com.memecommerce.session.port.usecase.query.CreateSessionQuery;
import com.memecommerce.session.port.usecase.snapshot.SessionSnapshot;

public interface SessionOutboundPortV1 {
  SessionSnapshot save(CreateSessionQuery command);
  void revoke(String userSub, String sessionType);
  SessionSnapshot findById(String sessionId, String sessionType);
  SessionSnapshot refresh(String sessionId);
}
