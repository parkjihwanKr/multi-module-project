package com.memecommerce.user.wiring.postconfirmation;

import com.memecommerce.platform.aws.ddb.AwsClients;
import com.memecommerce.platform.core.time.PlatformClocks;
import com.memecommerce.user.app.postconfirmation.PostConfirmationApplicationServiceImplV1;
import com.memecommerce.user.infra.factory.UserFactory;
import com.memecommerce.user.infra.identity.IdentityParserImpl;
import com.memecommerce.user.infra.repository.UserAtomicRepositoryImplV1;
import com.memecommerce.user.infra.repository.UserQueryRepositoryImplV1;
import com.memecommerce.user.infra.service.UserServiceImplV1;
import com.memecommerce.user.infra.validator.UserValidator;
import com.memecommerce.user.port.app.PostConfirmationApplicationServiceV1;
import com.memecommerce.user.port.generator.PubIdGenerator;
import com.memecommerce.user.port.identity.IdentityParser;
import com.memecommerce.user.port.repository.UserAtomicRepositoryV1;
import com.memecommerce.user.port.repository.UserQueryRepositoryV1;
import com.memecommerce.user.port.service.UserServiceV1;
import java.time.Clock;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public final class PostConfirmationWiring {
  private static final String USERS_TABLE =
      Optional.ofNullable(System.getenv("USERS_TABLE")).orElse("memecommerce-users");

  private static volatile PubIdGenerator cachedPubIdGenerator;
  private static volatile UserFactory cachedFactory;
  private static volatile UserValidator cachedValidator;
  private static volatile UserQueryRepositoryV1 cachedQueryRepository;
  private static volatile UserAtomicRepositoryV1 cachedAtomicRepository;
  private static volatile UserServiceV1 cachedUserService;
  private static volatile IdentityParser cachedIdentityParser;
  private static volatile PostConfirmationApplicationServiceV1 cachedApplicationService;

  private PostConfirmationWiring() {}

  public static PostConfirmationApplicationServiceV1 applicationService() {
    PostConfirmationApplicationServiceV1 local = cachedApplicationService;
    if (local != null) return local;
    synchronized (PostConfirmationWiring.class) {
      if (cachedApplicationService == null) {
        cachedApplicationService =
            new PostConfirmationApplicationServiceImplV1(userService(), identityParser());
      }
      return cachedApplicationService;
    }
  }

  private static UserServiceV1 userService() {
    UserServiceV1 local = cachedUserService;
    if (local != null) return local;
    synchronized (PostConfirmationWiring.class) {
      if (cachedUserService == null) {
        cachedUserService =
            new UserServiceImplV1(clock(), factory(), queryRepository(), atomicRepository());
      }
      return cachedUserService;
    }
  }

  private static UserFactory factory() {
    UserFactory local = cachedFactory;
    if (local != null) return local;
    synchronized (PostConfirmationWiring.class) {
      if (cachedFactory == null) cachedFactory = new UserFactory(pubIdGenerator());
      return cachedFactory;
    }
  }

  private static PubIdGenerator pubIdGenerator() {
    PubIdGenerator local = cachedPubIdGenerator;
    if (local != null) return local;
    synchronized (PostConfirmationWiring.class) {
      if (cachedPubIdGenerator == null) {
        cachedPubIdGenerator = PostConfirmationWiring::generatePubIdAfterRestore;
      }
      return cachedPubIdGenerator;
    }
  }

  private static String generatePubIdAfterRestore() {
    byte[] bytes = new byte[10];
    new SecureRandom().nextBytes(bytes);
    return "ns-" + Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
  }

  private static UserValidator validator() {
    UserValidator local = cachedValidator;
    if (local != null) return local;
    synchronized (PostConfirmationWiring.class) {
      if (cachedValidator == null) cachedValidator = new UserValidator();
      return cachedValidator;
    }
  }

  private static UserQueryRepositoryV1 queryRepository() {
    UserQueryRepositoryV1 local = cachedQueryRepository;
    if (local != null) return local;
    synchronized (PostConfirmationWiring.class) {
      if (cachedQueryRepository == null) {
        cachedQueryRepository =
            new UserQueryRepositoryImplV1(dynamoDbClient(), USERS_TABLE, validator());
      }
      return cachedQueryRepository;
    }
  }

  private static UserAtomicRepositoryV1 atomicRepository() {
    UserAtomicRepositoryV1 local = cachedAtomicRepository;
    if (local != null) return local;
    synchronized (PostConfirmationWiring.class) {
      if (cachedAtomicRepository == null) {
        cachedAtomicRepository =
            new UserAtomicRepositoryImplV1(dynamoDbClient(), USERS_TABLE, validator());
      }
      return cachedAtomicRepository;
    }
  }

  private static IdentityParser identityParser() {
    IdentityParser local = cachedIdentityParser;
    if (local != null) return local;
    synchronized (PostConfirmationWiring.class) {
      if (cachedIdentityParser == null) cachedIdentityParser = new IdentityParserImpl();
      return cachedIdentityParser;
    }
  }

  private static DynamoDbClient dynamoDbClient() {
    return AwsClients.DDB;
  }

  private static Clock clock() {
    return PlatformClocks.utc();
  }
}
