package com.memecommerce.user.infra.factory;

import com.memecommerce.user.infra.service.UserOutboundPortImplV1;
import com.memecommerce.user.port.export.UserOutboundPortV1;
import com.memecommerce.user.port.repository.UserRepositoryV1;

public class UserOutboundPortFactory {
  private UserOutboundPortFactory() {}

  private static volatile UserOutboundPortV1 SINGLETON;

  public static UserOutboundPortV1 fromEnv() {
    if (SINGLETON == null) {
      synchronized (UserOutboundPortFactory.class) {
        if (SINGLETON == null) {
          SINGLETON = build();
        }
      }
    }
    return SINGLETON;
  }

  private static UserOutboundPortV1 build() {
    UserRepositoryV1 repo = UserRepositoryFactory.fromEnv();
    return new UserOutboundPortImplV1(repo);
  }
}
