package com.memecommerce.global.sessions.factory;

import com.memecommerce.global.sessions.repository.SessionRepositoryImplV1;
import com.memecommerce.global.sessions.service.SessionStoreServiceImplV1;
import com.memecommerce.global.sessions.service.SessionStoreServiceV1;

public final class SessionStoreFactory {
  private SessionStoreFactory() {}

  public static SessionStoreServiceV1 fromEnv() {
    var repo = new SessionRepositoryImplV1();
    return new SessionStoreServiceImplV1(repo);
  }
}