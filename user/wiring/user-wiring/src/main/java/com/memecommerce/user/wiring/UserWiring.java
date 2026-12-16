package com.memecommerce.user.wiring;

import com.memecommerce.user.infra.repository.UserEmailAtomicRepositoryImplV1;
import com.memecommerce.user.infra.cognito.service.UserEmailIdentityAdapterV1;
import com.memecommerce.user.wiring.auth.refresh.AuthRefreshWiring;
import com.memecommerce.session.wiring.SessionWiring;
import com.memecommerce.user.app.UserEmailApplicationServiceImplV1;
import com.memecommerce.user.contract.app.UserEmailApplicationServiceV1;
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
import com.memecommerce.platform.wiring.LazyWiring;
import java.time.Clock;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

// 테스트 1
public final class UserWiring {
  private UserWiring(){}
  private static final Clock UTC_CLOCK = Clock.systemUTC();

  public static UserEmailApplicationServiceV1 emailApplicationService() {
    return EmailHolder.SERVICE;
  }

  private static final class EmailHolder {
    private static final UserEmailApplicationServiceV1 SERVICE =
        new UserEmailApplicationServiceImplV1(
            SessionWiring.sessionQueryOutboundPort(ddbClient()),
            SessionWiring.sessionCommandOutboundPort(ddbClient()),
            AuthRefreshWiring.service(ddbClient()),
            new UserEmailIdentityAdapterV1(CognitoIdentityProviderClients.create()),
            new UserEmailAtomicRepositoryImplV1(ddbClient(), ENV_TABLE, UTC_CLOCK),
            UTC_CLOCK);
  }

  private static final LazyWiring<UserValidator> cachedValidator =
      new LazyWiring<>(UserWiring.class);
  private static final LazyWiring<UserServiceV1> cachedService = new LazyWiring<>(UserWiring.class);
  private static final LazyWiring<UserQueryRepositoryV1> cachedCrudRepo =
      new LazyWiring<>(UserWiring.class);
  private static final LazyWiring<UserAtomicRepositoryV1> cachedAtomicRepo =
      new LazyWiring<>(UserWiring.class);
  private static final LazyWiring<PatchUserPolicyV1> cachedPatchUserPolicy =
      new LazyWiring<>(UserWiring.class);
  private static final LazyWiring<UserApplicationServiceV1> cachedApplicationService =
      new LazyWiring<>(UserWiring.class);
  private static final String ENV_TABLE
      = Optional.ofNullable(System.getenv("USERS_TABLE"))
      .orElse("memeowhub-users");
  private static final String USER_OUTBOX_TABLE = Optional.ofNullable(System.getenv("USER_OUTBOX_TABLE"))
      .orElse("memeowhub-user-outbox");
  private static final String COGNITO_USER_POOL_ID = System.getenv("COGNITO_USER_POOL_ID");
  private static DynamoDbClient ddbClient() {
    return AwsDdbClients.ddbClient();
  }
  private static Clock clock() {
    return UTC_CLOCK;
  }

  private static UserValidator validator() {
    return cachedValidator.get(() -> new UserValidator());
  }

  private static UserServiceV1 userService(DynamoDbClient dynamoDbClient) {
    return cachedService.get(
        () ->
            new UserServiceImplV1(
                clock(), null, queryRepo(dynamoDbClient), atomicRepo(dynamoDbClient)));
  }

  private static PatchUserPolicyV1 patchUserPolicy() {
    return cachedPatchUserPolicy.get(() -> new PatchUserPolicyImplV1());
  }

  private static UserQueryRepositoryV1 queryRepo(DynamoDbClient dynamoDbClient) {
    return cachedCrudRepo.get(
        () -> new UserQueryRepositoryImplV1(dynamoDbClient, ENV_TABLE, validator()));
  }

  private static UserAtomicRepositoryV1 atomicRepo(DynamoDbClient dynamoDbClient) {
    return cachedAtomicRepo.get(
        () ->
            new UserAtomicRepositoryImplV1(
                dynamoDbClient, ENV_TABLE, USER_OUTBOX_TABLE, validator()));
  }

  private static UserApplicationServiceV1 applicationService(
      DynamoDbClient dynamoDbClient, FileOutboundPortV1 fileOutboundPort) {
    return cachedApplicationService.get(
        () ->
            new UserApplicationServiceImplV1(
                userService(dynamoDbClient),
                fileOutboundPort,
                patchUserPolicy(),
                new CognitoUserAttributeCommandPortImplV1(
                    CognitoIdentityProviderClients.create(), COGNITO_USER_POOL_ID)));
  }

  public static UserApplicationServiceV1 applicationService() {
    DynamoDbClient dynamoDbClient = ddbClient();
    return applicationService(dynamoDbClient, FileExportWiring.outboundPort());
  }
}
