package com.memecommerce.global.sessions.factory;

import com.memecommerce.global.sessions.repository.SessionRepositoryImplV1;
import com.memecommerce.global.sessions.service.SessionStoreImplV1;
import com.memecommerce.global.sessions.service.SessionStoreV1;

public final class SessionStoreFactory {
  private SessionStoreFactory() {}

  public static SessionStoreV1 fromEnv() {
    var repo = new SessionRepositoryImplV1();
    return new SessionStoreImplV1(repo);
  }
}