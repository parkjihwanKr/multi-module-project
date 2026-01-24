package com.memecommerce.user.infra.factory;

import com.memecommerce.user.infra.service.UserServiceImplV1;
import com.memecommerce.user.port.repository.UserRepositoryV1;
import com.memecommerce.user.port.service.UserServiceV1;

/** Infra 조립 전용 Factory: 트리거/HTTP 어디서든 호출 가능 */
public final class UserServiceFactory {
  private static volatile UserServiceV1 SINGLETON;
  private UserServiceFactory() {}

  /**
   * 프로덕션/람다에서 주로 사용
   */
  public static UserServiceV1 fromEnv() {
    if (SINGLETON == null) {
      synchronized (UserServiceFactory.class) {
        if (SINGLETON == null) {
          SINGLETON = build();
        }
      }
    }
    return SINGLETON;
  }

  private static UserServiceV1 build() {
    UserRepositoryV1 repo = UserRepositoryFactory.fromEnv();
    return new UserServiceImplV1(repo);
  }
}
