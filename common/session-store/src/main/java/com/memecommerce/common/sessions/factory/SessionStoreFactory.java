package com.memecommerce.common.sessions.factory;

import com.memecommerce.common.sessions.service.SessionStoreServiceImplV1;
import com.memecommerce.common.sessions.service.SessionStoreServiceV1;
import com.memecommerce.common.sessions.repository.SessionRepositoryImplV1;

public final class SessionStoreFactory {
  private SessionStoreFactory() {}

  public static SessionStoreServiceV1 fromEnv() {
    var repo = new SessionRepositoryImplV1();
    return new SessionStoreServiceImplV1(repo);
  }
}