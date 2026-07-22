package com.memecommerce.user.wiring;

import com.memecommerce.file.port.export.service.FileOutboundPortV1;
import com.memecommerce.file.wiring.export.FileExportWiring;
import com.memecommerce.platform.aws.ddb.AwsDdbClients;
import com.memecommerce.user.app.UserApplicationServiceImplV1;
import com.memecommerce.user.app.policy.PatchUserPolicyImplV1;
import com.memecommerce.user.app.policy.PatchUserPolicyV1;
import com.memecommerce.user.contract.app.UserApplicationServiceV1;
import com.memecommerce.user.infra.repository.UserAtomicRepositoryImplV1;
import com.memecommerce.user.infra.cognito.client.CognitoIdentityProviderClients;
import com.memecommerce.user.infra.cognito.service.CognitoUserAttributeCommandPortImplV1;
import com.memecommerce.user.infra.repository.UserQueryRepositoryImplV1;
import com.memecommerce.user.infra.service.UserServiceImplV1;
import com.memecommerce.user.infra.validator.UserValidator;
import com.memecommerce.user.port.repository.UserAtomicRepositoryV1;
import com.memecommerce.user.port.repository.UserQueryRepositoryV1;
import com.memecommerce.user.port.service.UserServiceV1;
import java.time.Clock;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

// 테스트 1
public final class UserWiring {
  private UserWiring(){}
  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static volatile UserValidator cachedValidator;
  private static volatile UserServiceV1 cachedService;
  private static volatile UserQueryRepositoryV1 cachedCrudRepo;
  private static volatile UserAtomicRepositoryV1 cachedAtomicRepo;
  private static volatile PatchUserPolicyV1 cachedPatchUserPolicy;
  private static volatile UserApplicationServiceV1 cachedApplicationService;
  private static final String ENV_TABLE
      = Optional.ofNullable(System.getenv("USERS_TABLE"))
      .orElse("memeowhub-users");
  private static final String COGNITO_USER_POOL_ID = System.getenv("COGNITO_USER_POOL_ID");
  private static DynamoDbClient ddbClient() {
    return AwsDdbClients.ddbClient();
  }
  private static Clock clock() {
    return UTC_CLOCK;
  }

  private static UserValidator validator() {
    UserValidator local = cachedValidator;
    if (local != null) return local;

    synchronized (UserWiring.class) {
      if (cachedValidator == null) {
        cachedValidator = new UserValidator();
      }
      return cachedValidator;
    }
  }

  private static UserServiceV1 userService(DynamoDbClient dynamoDbClient) {
    UserServiceV1 local = cachedService;
    if (local != null) return local;

    synchronized (UserWiring.class) {
      if (cachedService == null) {
        cachedService = new UserServiceImplV1(
            clock(), null, queryRepo(dynamoDbClient), atomicRepo(dynamoDbClient));
      }
      return cachedService;
    }
  }

  private static PatchUserPolicyV1 patchUserPolicy() {
    PatchUserPolicyV1 local = cachedPatchUserPolicy;
    if (local != null) return local;

    synchronized (UserWiring.class) {
      if (cachedPatchUserPolicy == null) {
        cachedPatchUserPolicy = new PatchUserPolicyImplV1();
      }
      return cachedPatchUserPolicy;
    }
  }

  private static UserQueryRepositoryV1 queryRepo(DynamoDbClient dynamoDbClient) {
    UserQueryRepositoryV1 local = cachedCrudRepo;
    if (local != null) return local;

    synchronized (UserWiring.class) {
      if (cachedCrudRepo == null) {
        cachedCrudRepo = new UserQueryRepositoryImplV1(
            dynamoDbClient, ENV_TABLE, validator());
      }
      return cachedCrudRepo;
    }
  }

  private static UserAtomicRepositoryV1 atomicRepo(DynamoDbClient dynamoDbClient) {
    UserAtomicRepositoryV1 local = cachedAtomicRepo;
    if (local != null) return local;

    synchronized (UserWiring.class) {
      if (cachedAtomicRepo == null) {
        cachedAtomicRepo = new UserAtomicRepositoryImplV1(dynamoDbClient, ENV_TABLE, validator());
      }
      return cachedAtomicRepo;
    }
  }

  private static UserApplicationServiceV1 applicationService(
      DynamoDbClient dynamoDbClient,
      FileOutboundPortV1 fileOutboundPort) {
    UserApplicationServiceV1 local = cachedApplicationService;
    if (local != null) return local;

    synchronized (UserWiring.class) {
      if (cachedApplicationService == null) {
        cachedApplicationService
            = new UserApplicationServiceImplV1(
                userService(dynamoDbClient), fileOutboundPort, patchUserPolicy(),
                new CognitoUserAttributeCommandPortImplV1(
                    CognitoIdentityProviderClients.create(), COGNITO_USER_POOL_ID));
      }
      return cachedApplicationService;
    }
  }

  public static UserApplicationServiceV1 applicationService() {
    DynamoDbClient dynamoDbClient = ddbClient();
    return applicationService(dynamoDbClient, FileExportWiring.outboundPort());
  }
}
