package com.memecommerce.session.port.export;

import com.memecommerce.session.port.usecase.command.CreateSessionCommand;
import com.memecommerce.session.port.usecase.command.DeleteSessionCommand;
import com.memecommerce.session.port.usecase.command.UpsertSessionCommand;
import com.memecommerce.session.port.usecase.snapshot.SessionSnapshot;

public interface SessionCommandOutboundPortV1 {
  SessionSnapshot save(CreateSessionCommand command);
  SessionSnapshot upsert(UpsertSessionCommand command);
  void delete(DeleteSessionCommand command);
}
