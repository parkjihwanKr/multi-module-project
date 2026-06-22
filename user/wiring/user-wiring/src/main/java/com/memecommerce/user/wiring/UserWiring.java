package com.memecommerce.user.wiring;

import com.memecommerce.file.port.export.FileOutboundPortV1;
import com.memecommerce.platform.aws.ddb.AwsClients;
import com.memecommerce.platform.core.time.PlatformClocks;
import com.memecommerce.user.app.UserApplicationServiceImplV1;
import com.memecommerce.user.app.policy.PatchUserPolicyImplV1;
import com.memecommerce.user.app.policy.PatchUserPolicyV1;
import com.memecommerce.user.auth.contract.app.AuthApplicationServiceV1;
import com.memecommerce.user.export.infra.UserQueryOutboundPortImplV1;
import com.memecommerce.user.infra.factory.UserFactory;
import com.memecommerce.user.infra.generator.PubIdGeneratorImplV1;
import com.memecommerce.user.infra.repository.UserAtomicRepositoryImplV1;
import com.memecommerce.user.infra.repository.UserQueryRepositoryImplV1;
import com.memecommerce.user.infra.service.UserServiceImplV1;
import com.memecommerce.user.infra.validator.UserValidator;
import com.memecommerce.user.contract.app.UserApplicationServiceV1;
import com.memecommerce.user.contract.client.UserQueryOutboundPortV1;
import com.memecommerce.user.export.generator.PubIdGenerator;
import com.memecommerce.user.export.repository.UserAtomicRepositoryV1;
import com.memecommerce.user.export.repository.UserQueryRepositoryV1;
import com.memecommerce.user.export.service.UserServiceV1;
import java.time.Clock;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public final class UserWiring {
  private UserWiring(){}
  private static volatile UserFactory cachedFactory;
  private static volatile PubIdGenerator cachedPubIdGenerator;
  private static volatile UserValidator cachedValidator;
  private static volatile UserServiceV1 cachedService;
  private static volatile UserApplicationServiceV1 userApplicationService;
  private static volatile AuthApplicationServiceV1 authApplicationService;
  private static volatile UserQueryRepositoryV1 cachedCrudRepo;
  private static volatile UserAtomicRepositoryV1 cachedAtomicRepo;
  private static volatile PatchUserPolicyV1 cachedPatchUserPolicy;
  private static volatile UserApplicationServiceV1 cachedApplicationService;
  private static volatile UserQueryOutboundPortV1 cachedPort;
  private static final String ENV_TABLE
      = Optional.ofNullable(System.getenv("USERS_TABLE"))
      .orElse("memecommerce-users");

  private static DynamoDbClient ddbClient() {
    return AwsClients.DDB;
  }

  private static Clock clock() {
    return PlatformClocks.utc();
  }

  public static PubIdGenerator pubIdGenerator(){
    PubIdGenerator local = cachedPubIdGenerator;
    if (local != null) return local;

    synchronized (UserWiring.class) {
      if (cachedPubIdGenerator == null) {
        cachedPubIdGenerator = new PubIdGeneratorImplV1();
      }
      return cachedPubIdGenerator;
    }
  }

  public static UserFactory factory() {
    UserFactory local = cachedFactory;
    if (local != null) return local;

    synchronized (UserWiring.class) {
      if (cachedFactory == null) {
        cachedFactory = new UserFactory(pubIdGenerator());
      }
      return cachedFactory;
    }
  }

  public static UserValidator validator() {
    UserValidator local = cachedValidator;
    if (local != null) return local;

    synchronized (UserWiring.class) {
      if (cachedValidator == null) {
        cachedValidator = new UserValidator();
      }
      return cachedValidator;
    }
  }

  public static UserServiceV1 userService() {
    UserServiceV1 local = cachedService;
    if (local != null) return local;

    synchronized (UserWiring.class) {
      if (cachedService == null) {
        cachedService = new UserServiceImplV1(
            clock(), factory(), queryRepo(), atomicRepo());
      }
      return cachedService;
    }
  }

  public static PatchUserPolicyV1 patchUserPolicy() {
    PatchUserPolicyV1 local = cachedPatchUserPolicy;
    if (local != null) return local;

    synchronized (UserWiring.class) {
      if (cachedPatchUserPolicy == null) {
        cachedPatchUserPolicy = new PatchUserPolicyImplV1();
      }
      return cachedPatchUserPolicy;
    }
  }

  public static UserQueryRepositoryV1 queryRepo() {
    UserQueryRepositoryV1 local = cachedCrudRepo;
    if (local != null) return local;

    synchronized (UserWiring.class) {
      if (cachedCrudRepo == null) {
        cachedCrudRepo = new UserQueryRepositoryImplV1(
            ddbClient(), ENV_TABLE, validator());
      }
      return cachedCrudRepo;
    }
  }

  public static UserAtomicRepositoryV1 atomicRepo() {
    UserAtomicRepositoryV1 local = cachedAtomicRepo;
    if (local != null) return local;

    synchronized (UserWiring.class) {
      if (cachedAtomicRepo == null) {
        cachedAtomicRepo = new UserAtomicRepositoryImplV1(ddbClient(), ENV_TABLE, validator());
      }
      return cachedAtomicRepo;
    }
  }

  public static UserApplicationServiceV1 applicationService(
      FileOutboundPortV1 fileOutboundPort) {
    UserApplicationServiceV1 local = cachedApplicationService;
    if (local != null) return local;

    synchronized (UserWiring.class) {
      if (cachedApplicationService == null) {
        cachedApplicationService
            = new UserApplicationServiceImplV1(userService(), fileOutboundPort, patchUserPolicy());
      }
      return cachedApplicationService;
    }
  }

  public static UserQueryOutboundPortV1 useOutboundPort(){
    UserQueryOutboundPortV1 local = cachedPort;
    if (local != null) return local;

    synchronized (UserWiring.class) {
      if (cachedPort == null) {
        cachedPort = new UserQueryOutboundPortImplV1(queryRepo());
      }
      return cachedPort;
    }
  }
}
