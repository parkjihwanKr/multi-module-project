package com.memecommerce.session.port.export;

import com.memecommerce.session.port.usecase.command.CreateSessionCommand;
import com.memecommerce.session.port.usecase.command.DeleteSessionCommand;
import com.memecommerce.session.port.usecase.query.GetSessionQuery;
import com.memecommerce.session.port.usecase.command.UpsertSessionCommand;
import com.memecommerce.session.port.usecase.snapshot.SessionSnapshot;

public interface SessionQueryOutboundPortV1 {
  SessionSnapshot save(CreateSessionCommand query);
  SessionSnapshot findById(GetSessionQuery query);
  SessionSnapshot upsert(UpsertSessionCommand query);
  void delete(DeleteSessionCommand query);
}
