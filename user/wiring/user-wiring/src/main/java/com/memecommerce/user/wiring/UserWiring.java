package com.memecommerce.user.wiring;

import com.memecommerce.common.infra.aws.AwsClients;
import com.memecommerce.file.port.export.FileOutboundPortV1;
import com.memecommerce.user.app.service.UserApplicationServiceImplV1;
import com.memecommerce.user.infra.export.UserOutboundPortImplV1;
import com.memecommerce.user.infra.factory.UserFactory;
import com.memecommerce.user.infra.repository.UserRepositoryImplV1;
import com.memecommerce.user.infra.service.UserServiceImplV1;
import com.memecommerce.user.port.export.UserOutboundPortV1;
import com.memecommerce.user.port.repository.UserRepositoryV1;
import com.memecommerce.user.port.service.UserApplicationServiceV1;
import com.memecommerce.user.port.service.UserServiceV1;
import java.time.Clock;
import java.util.Optional;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;

public final class UserWiring {
  private UserWiring(){}
  private static volatile UserFactory cachedFactory;
  private static volatile UserServiceV1 cachedService;
  private static volatile UserRepositoryV1 cachedRepo;
  private static volatile UserApplicationServiceV1 cachedApplicationService;
  private static volatile UserOutboundPortV1 cachedPort;
  private static final Clock clock = Clock.systemUTC();
  private static final String ENV_TABLE
      = Optional.ofNullable(System.getenv("USERS_TABLE"))
      .orElse("memecommerce-users");

  private static DynamoDbEnhancedClient enhancedClient() {
    return AwsClients.ENH;
  }

  public static UserFactory userFactory() {
    UserFactory local = cachedFactory;
    if (local != null) return local;

    synchronized (UserWiring.class) {
      if (cachedFactory == null) {
        cachedFactory = new UserFactory(clock);
      }
      return cachedFactory;
    }
  }

  public static UserServiceV1 userService() {
    UserServiceV1 local = cachedService;
    if (local != null) return local;

    synchronized (UserWiring.class) {
      if (cachedService == null) {
        cachedService = new UserServiceImplV1(userFactory(), userRepo());
      }
      return cachedService;
    }
  }

  public static UserRepositoryV1 userRepo() {
    UserRepositoryV1 local = cachedRepo;
    if (local != null) return local;

    synchronized (UserWiring.class) {
      if (cachedRepo == null) {
        cachedRepo = new UserRepositoryImplV1(enhancedClient(), ENV_TABLE);
      }
      return cachedRepo;
    }
  }

  public static UserApplicationServiceV1 userApplicationService(
      FileOutboundPortV1 fileOutboundPort) {
    UserApplicationServiceV1 local = cachedApplicationService;
    if (local != null) return local;

    synchronized (UserWiring.class) {
      if (cachedApplicationService == null) {
        cachedApplicationService
            = new UserApplicationServiceImplV1(userService(), fileOutboundPort);
      }
      return cachedApplicationService;
    }
  }

  public static UserOutboundPortV1 useOutboundPort(){
    UserOutboundPortV1 local = cachedPort;
    if (local != null) return local;

    synchronized (UserWiring.class) {
      if (cachedPort == null) {
        cachedPort = new UserOutboundPortImplV1(userRepo());
      }
      return cachedPort;
    }
  }
}
