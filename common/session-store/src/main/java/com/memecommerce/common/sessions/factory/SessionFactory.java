package com.memecommerce.common.sessions.factory;

import com.memecommerce.common.sessions.repository.SessionRepositoryImplV1;
import com.memecommerce.common.sessions.service.SessionServiceImplV1;
import com.memecommerce.common.sessions.service.SessionServiceV1;

public final class SessionFactory {
  private SessionFactory() {}

  public static SessionServiceV1 fromEnv() {
    var repo = new SessionRepositoryImplV1();
    return new SessionServiceImplV1(repo);
  }
}