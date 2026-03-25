package com.memecommerce.session.port.export;

import com.memecommerce.session.port.usecase.query.CreateSessionQuery;
import com.memecommerce.session.port.usecase.query.DeleteSessionQuery;
import com.memecommerce.session.port.usecase.query.GetSessionQuery;
import com.memecommerce.session.port.usecase.query.UpsertSessionQuery;
import com.memecommerce.session.port.usecase.snapshot.SessionSnapshot;

public interface SessionQueryOutboundPortV1 {
  SessionSnapshot save(CreateSessionQuery query);
  SessionSnapshot findById(GetSessionQuery query);
  SessionSnapshot upsert(UpsertSessionQuery query);
  void delete(DeleteSessionQuery query);
}
