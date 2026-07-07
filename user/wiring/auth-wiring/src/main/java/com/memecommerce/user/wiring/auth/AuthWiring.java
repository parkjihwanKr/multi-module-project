package com.memecommerce.user.wiring.auth;

import com.memecommerce.platform.aws.ddb.AwsDdbClients;
import com.memecommerce.user.app.auth.PostAuthenticationApplicationServiceImplV1;
import com.memecommerce.user.app.auth.PostConfirmationApplicationServiceImplV1;
import com.memecommerce.user.auth.contract.app.PostAuthenticationApplicationServiceV1;
import com.memecommerce.user.auth.contract.app.PostConfirmationApplicationServiceV1;
import com.memecommerce.user.auth.infra.identity.IdentityParserImpl;
import com.memecommerce.user.infra.repository.UserAtomicRepositoryImplV1;
import com.memecommerce.user.infra.repository.UserQueryRepositoryImplV1;
import com.memecommerce.user.infra.service.UserServiceImplV1;
import com.memecommerce.user.infra.validator.UserValidator;
import com.memecommerce.user.port.repository.UserAtomicRepositoryV1;
import com.memecommerce.user.port.repository.UserQueryRepositoryV1;
import com.memecommerce.user.port.service.UserServiceV1;
import java.time.Clock;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public final class AuthWiring {

  private static final String USERS_TABLE =
      Optional.ofNullable(System.getenv("USERS_TABLE")).orElse("memeowhub-users");
  private static volatile UserValidator cachedUserValidator;
  private static volatile UserQueryRepositoryV1 cachedUserQueryRepository;
  private static volatile UserAtomicRepositoryV1 cachedUserAtomicRepository;
  private static volatile UserServiceV1 cachedService;
  private static volatile PostConfirmationApplicationServiceV1 cachedPostConfirmationApplicationService;
  private static volatile PostAuthenticationApplicationServiceV1 cachedPostAuthenticationApplicationService;

  private AuthWiring() {}

  private static DynamoDbClient ddbClient() {
    return AwsDdbClients.ddbClient();
  }

  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static Clock clock() {
    return UTC_CLOCK;
  }
  private static UserValidator userValidator() {
    UserValidator local = cachedUserValidator;
    if (local != null) {
      return local;
    }
    synchronized (AuthWiring.class) {
      if (cachedUserValidator == null) {
        cachedUserValidator = new UserValidator();
      }
      return cachedUserValidator;
    }
  }

  private static UserQueryRepositoryV1 userQueryRepository() {
    UserQueryRepositoryV1 local = cachedUserQueryRepository;
    if (local != null) {
      return local;
    }
    synchronized (AuthWiring.class) {
      if (cachedUserQueryRepository == null) {
        cachedUserQueryRepository =
            new UserQueryRepositoryImplV1(ddbClient(), USERS_TABLE, userValidator());
      }
      return cachedUserQueryRepository;
    }
  }

  private static UserAtomicRepositoryV1 userAtomicRepository() {
    UserAtomicRepositoryV1 local = cachedUserAtomicRepository;
    if (local != null) {
      return local;
    }
    synchronized (AuthWiring.class) {
      if (cachedUserAtomicRepository == null) {
        cachedUserAtomicRepository =
            new UserAtomicRepositoryImplV1(ddbClient(), USERS_TABLE, userValidator());
      }
      return cachedUserAtomicRepository;
    }
  }

  private static UserServiceV1 userService() {
    UserServiceV1 local = cachedService;
    if (local != null) {
      return local;
    }

    synchronized (AuthWiring.class) {
      if (cachedService == null) {
        cachedService =
            new UserServiceImplV1(
                clock(), null, userQueryRepository(), userAtomicRepository());
      }
      return cachedService;
    }
  }

  public static PostConfirmationApplicationServiceV1 postConfirmationApplicationService() {
    PostConfirmationApplicationServiceV1 local = cachedPostConfirmationApplicationService;
    if (local != null) {
      return local;
    }

    synchronized (AuthWiring.class) {
      if (cachedPostConfirmationApplicationService == null) {
        cachedPostConfirmationApplicationService =
            new PostConfirmationApplicationServiceImplV1(userService(), new IdentityParserImpl());
      }
      return cachedPostConfirmationApplicationService;
    }
  }

  public static PostAuthenticationApplicationServiceV1 postAuthenticationApplicationService() {
    PostAuthenticationApplicationServiceV1 local = cachedPostAuthenticationApplicationService;
    if (local != null) {
      return local;
    }

    synchronized (AuthWiring.class) {
      if (cachedPostAuthenticationApplicationService == null) {
        cachedPostAuthenticationApplicationService =
            new PostAuthenticationApplicationServiceImplV1(userService());
      }
      return cachedPostAuthenticationApplicationService;
    }
  }
}
