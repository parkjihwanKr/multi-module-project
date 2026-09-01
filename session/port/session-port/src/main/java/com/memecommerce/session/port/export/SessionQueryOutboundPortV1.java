package com.memecommerce.session.port.export;

import com.memecommerce.session.port.usecase.query.GetSessionQuery;
import com.memecommerce.session.port.usecase.snapshot.SessionAuthorizationSnapshot;
import com.memecommerce.session.port.usecase.snapshot.SessionSnapshot;

public interface SessionQueryOutboundPortV1 {
  SessionSnapshot findById(GetSessionQuery query);
  SessionAuthorizationSnapshot findAuthorizationById(GetSessionQuery query);
}
