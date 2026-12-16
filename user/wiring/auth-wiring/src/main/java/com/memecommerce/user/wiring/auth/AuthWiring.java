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
import com.memecommerce.platform.wiring.LazyWiring;
import java.time.Clock;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public final class AuthWiring {

  private static final String USERS_TABLE =
      Optional.ofNullable(System.getenv("USERS_TABLE")).orElse("memeowhub-users");
  private static final String USERS_OUTBOX_TABLE =
      Optional.ofNullable(System.getenv("USERS_TABLE")).orElse("memeowhub-user-outbox");
  private static final LazyWiring<UserValidator> cachedUserValidator =
      new LazyWiring<>(AuthWiring.class);
  private static final LazyWiring<UserQueryRepositoryV1> cachedUserQueryRepository =
      new LazyWiring<>(AuthWiring.class);
  private static final LazyWiring<UserAtomicRepositoryV1> cachedUserAtomicRepository =
      new LazyWiring<>(AuthWiring.class);
  private static final LazyWiring<UserServiceV1> cachedService = new LazyWiring<>(AuthWiring.class);
  private static final LazyWiring<PostConfirmationApplicationServiceV1>
      cachedPostConfirmationApplicationService = new LazyWiring<>(AuthWiring.class);
  private static final LazyWiring<PostAuthenticationApplicationServiceV1>
      cachedPostAuthenticationApplicationService = new LazyWiring<>(AuthWiring.class);

  private AuthWiring() {}

  private static DynamoDbClient ddbClient() {
    return AwsDdbClients.ddbClient();
  }

  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static Clock clock() {
    return UTC_CLOCK;
  }

  private static UserValidator userValidator() {
    return cachedUserValidator.get(() -> new UserValidator());
  }

  private static UserQueryRepositoryV1 userQueryRepository() {
    return cachedUserQueryRepository.get(
        () -> new UserQueryRepositoryImplV1(ddbClient(), USERS_TABLE, userValidator()));
  }

  private static UserAtomicRepositoryV1 userAtomicRepository() {
    return cachedUserAtomicRepository.get(
        () ->
            new UserAtomicRepositoryImplV1(
                ddbClient(), USERS_TABLE, USERS_OUTBOX_TABLE, userValidator()));
  }

  private static UserServiceV1 userService() {
    return cachedService.get(
        () -> new UserServiceImplV1(clock(), null, userQueryRepository(), userAtomicRepository()));
  }

  public static PostConfirmationApplicationServiceV1 postConfirmationApplicationService() {
    return cachedPostConfirmationApplicationService.get(
        () ->
            new PostConfirmationApplicationServiceImplV1(userService(), new IdentityParserImpl()));
  }

  public static PostAuthenticationApplicationServiceV1 postAuthenticationApplicationService() {
    return cachedPostAuthenticationApplicationService.get(
        () -> new PostAuthenticationApplicationServiceImplV1(userService()));
  }
}
