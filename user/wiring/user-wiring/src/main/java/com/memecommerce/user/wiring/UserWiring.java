package com.memecommerce.user.wiring;

import com.memecommerce.user.infra.factory.UserRepositoryFactory;
import com.memecommerce.user.infra.service.UserOutboundPortImplV1;
import com.memecommerce.user.infra.service.UserServiceImplV1;
import com.memecommerce.user.port.export.UserOutboundPortV1;
import com.memecommerce.user.port.repository.UserRepositoryV1;
import com.memecommerce.user.port.service.UserServiceV1;

public final class UserWiring {
  private UserWiring(){}
  private static volatile UserServiceV1 cachedService;
  private static volatile UserOutboundPortV1 cachedPort;

  public static UserServiceV1 userService() {
    UserServiceV1 local = cachedService;
    if (local != null) return local;

    synchronized (UserWiring.class) {
      if (cachedService == null) {
        UserRepositoryV1 repo = UserRepositoryFactory.fromEnv();
        cachedService = new UserServiceImplV1(repo);
      }
      return cachedService;
    }
  }

  public static UserOutboundPortV1 useOutboundPort(){
    UserOutboundPortV1 local = cachedPort;
    if (local != null) return local;

    synchronized (UserWiring.class) {
      if (cachedPort == null) {
        UserRepositoryV1 repo = UserRepositoryFactory.fromEnv();
        cachedPort = new UserOutboundPortImplV1(repo);
      }
      return cachedPort;
    }
  }
}
