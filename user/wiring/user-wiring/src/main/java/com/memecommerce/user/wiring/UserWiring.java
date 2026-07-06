package com.memecommerce.user.wiring;

import com.memecommerce.platform.aws.ddb.AwsDdbClients;

import com.memecommerce.file.port.export.service.FileOutboundPortV1;
import com.memecommerce.file.wiring.export.FileExportWiring;
import com.memecommerce.user.app.UserApplicationServiceImplV1;
import com.memecommerce.user.app.policy.PatchUserPolicyImplV1;
import com.memecommerce.user.app.policy.PatchUserPolicyV1;
import com.memecommerce.user.contract.app.UserApplicationServiceV1;
import com.memecommerce.user.infra.factory.UserFactory;
import com.memecommerce.user.infra.generator.PubIdGeneratorImplV1;
import com.memecommerce.user.infra.repository.UserAtomicRepositoryImplV1;
import com.memecommerce.user.infra.repository.UserQueryRepositoryImplV1;
import com.memecommerce.user.infra.service.UserServiceImplV1;
import com.memecommerce.user.infra.validator.UserValidator;
import com.memecommerce.user.port.generator.PubIdGenerator;
import com.memecommerce.user.port.repository.UserAtomicRepositoryV1;
import com.memecommerce.user.port.repository.UserQueryRepositoryV1;
import com.memecommerce.user.port.service.UserServiceV1;
import java.time.Clock;
import java.time.Duration;
import java.util.Optional;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.core.retry.RetryPolicy;
import software.amazon.awssdk.http.SdkHttpClient;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public final class UserWiring {
  private UserWiring(){}
  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static volatile UserFactory cachedFactory;
  private static volatile PubIdGenerator cachedPubIdGenerator;
  private static volatile UserValidator cachedValidator;
  private static volatile UserServiceV1 cachedService;
  private static volatile UserQueryRepositoryV1 cachedCrudRepo;
  private static volatile UserAtomicRepositoryV1 cachedAtomicRepo;
  private static volatile SdkHttpClient cachedAwsHttpClient;
  private static volatile DynamoDbClient cachedDdbClient;
  private static volatile PatchUserPolicyV1 cachedPatchUserPolicy;
  private static volatile UserApplicationServiceV1 cachedApplicationService;
  private static final String ENV_TABLE
      = Optional.ofNullable(System.getenv("USERS_TABLE"))
      .orElse("memeowhub-users");
  private static final Region REGION =
      Region.of(Optional.ofNullable(System.getenv("AWS_REGION")).orElse("ap-northeast-2"));

  private static DynamoDbClient ddbClient() {
    return AwsDdbClients.ddbClient();
  }

  private static SdkHttpClient awsHttpClient() {
    SdkHttpClient local = cachedAwsHttpClient;
    if (local != null) return local;

    synchronized (UserWiring.class) {
      if (cachedAwsHttpClient == null) {
        cachedAwsHttpClient =
            UrlConnectionHttpClient.builder()
                .connectionTimeout(Duration.ofMillis(400))
                .socketTimeout(Duration.ofSeconds(3))
                .build();
      }
      return cachedAwsHttpClient;
    }
  }

  private static ClientOverrideConfiguration ddbOverrides() {
    return ClientOverrideConfiguration.builder()
        .apiCallAttemptTimeout(Duration.ofMillis(800))
        .apiCallTimeout(Duration.ofSeconds(3))
        .retryPolicy(RetryPolicy.builder().numRetries(1).build())
        .build();
  }

  private static Clock clock() {
    return UTC_CLOCK;
  }

  private static PubIdGenerator pubIdGenerator(){
    PubIdGenerator local = cachedPubIdGenerator;
    if (local != null) return local;

    synchronized (UserWiring.class) {
      if (cachedPubIdGenerator == null) {
        cachedPubIdGenerator = new PubIdGeneratorImplV1();
      }
      return cachedPubIdGenerator;
    }
  }

  private static UserFactory factory() {
    UserFactory local = cachedFactory;
    if (local != null) return local;

    synchronized (UserWiring.class) {
      if (cachedFactory == null) {
        cachedFactory = new UserFactory(pubIdGenerator());
      }
      return cachedFactory;
    }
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
            clock(), factory(), queryRepo(dynamoDbClient), atomicRepo(dynamoDbClient));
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
                userService(dynamoDbClient), fileOutboundPort, patchUserPolicy());
      }
      return cachedApplicationService;
    }
  }

  public static UserApplicationServiceV1 applicationService() {
    DynamoDbClient dynamoDbClient = ddbClient();
    return applicationService(dynamoDbClient, FileExportWiring.outboundPort());
  }
}
