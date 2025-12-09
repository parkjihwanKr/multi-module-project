package com.memecommerce.platform.adapters.lambda.user;

import com.memecommerce.user.infra.factory.UserServiceFactory;
import com.memecommerce.user.port.service.UserServiceV1;

public final class UserPorts {
  private static final UserServiceV1 USER_SERVICE = create();
  private UserPorts(){}
  private static UserServiceV1 create(){
    return UserServiceFactory.fromEnv();
  }
  public static UserServiceV1 userService() {
    return USER_SERVICE;
  }
}
