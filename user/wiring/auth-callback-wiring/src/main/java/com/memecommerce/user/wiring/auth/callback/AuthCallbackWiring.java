package com.memecommerce.user.wiring.auth.callback;

import com.memecommerce.platform.aws.ddb.AwsDdbClients;
import com.memecommerce.session.wiring.SessionWiring;
import com.memecommerce.user.app.auth.callback.AuthCallbackApplicationServiceImplV1;
import com.memecommerce.user.auth.contract.app.AuthCallbackApplicationServiceV1;
import com.memecommerce.user.port.auth.callback.service.AuthCallbackServiceV1;
import com.memecommerce.user.wiring.auth.infra.AuthInfraWiring;
import com.memeocmmerce.user.infra.auth.callback.repository.AuthCallbackRepositoryV1;
import com.memeocmmerce.user.infra.auth.callback.service.AuthCallbackServiceImplV1;
import com.memeocmmerce.user.infra.auth.callback.validator.AuthCallbackValidator;
import com.memecommerce.platform.wiring.LazyWiring;
import java.time.Clock;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public final class AuthCallbackWiring {
  private AuthCallbackWiring(){}
  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static final String USERS_TABLE = Optional.ofNullable(System.getenv("USERS_TABLE"))
      .orElse("memeowhub-users");
  private static final LazyWiring<AuthCallbackApplicationServiceV1> cachedApplicationService =
      new LazyWiring<>(AuthCallbackWiring.class);
  private static final LazyWiring<AuthCallbackServiceV1> cachedService =
      new LazyWiring<>(AuthCallbackWiring.class);
  private static final LazyWiring<AuthCallbackRepositoryV1> cachedRepository =
      new LazyWiring<>(AuthCallbackWiring.class);
  private static final LazyWiring<AuthCallbackValidator> cachedValidator =
      new LazyWiring<>(AuthCallbackWiring.class);
  private static final LazyWiring<DynamoDbClient> cachedDdbClient =
      new LazyWiring<>(AuthCallbackWiring.class);

  public static AuthCallbackApplicationServiceV1 applicationService() {
    return cachedApplicationService.get(
        () -> {
          DynamoDbClient dynamoDbClient = ddbClient();
          return new AuthCallbackApplicationServiceImplV1(
              service(dynamoDbClient), SessionWiring.sessionCommandOutboundPort(dynamoDbClient));
        });
  }

  private static AuthCallbackServiceV1 service(DynamoDbClient dynamoDbClient) {
    return cachedService.get(
        () ->
            new AuthCallbackServiceImplV1(
                AuthInfraWiring.envProvider(),
                repository(dynamoDbClient),
                AuthInfraWiring.cognitoTokenClientImpl(),
                UTC_CLOCK));
  }

  private static AuthCallbackRepositoryV1 repository(DynamoDbClient dynamoDbClient) {
    return cachedRepository.get(
        () -> new AuthCallbackRepositoryV1(dynamoDbClient, USERS_TABLE, validator()));
  }

  private static DynamoDbClient ddbClient() {
    return cachedDdbClient.get(() -> AwsDdbClients.ddbClient());
  }

  private static AuthCallbackValidator validator() {
    return cachedValidator.get(() -> new AuthCallbackValidator());
  }
}
