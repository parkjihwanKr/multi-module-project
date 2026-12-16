package com.memecommerce.user.wiring.auth.refresh;

import com.memecommerce.platform.aws.ddb.AwsDdbClients;
import com.memecommerce.session.wiring.SessionWiring;
import com.memecommerce.user.app.auth.refresh.AuthRefreshApplicationServiceImplV1;
import com.memecommerce.user.auth.contract.app.AuthRefreshApplicationServiceV1;
import com.memecommerce.user.infra.auth.refresh.repository.AuthRefreshRepositoryV1;
import com.memecommerce.user.infra.auth.refresh.service.AuthRefreshServiceImplV1;
import com.memecommerce.user.infra.auth.refresh.validator.AuthRefreshValidator;
import com.memecommerce.user.port.auth.refresh.service.AuthRefreshServiceV1;
import com.memecommerce.user.wiring.auth.infra.AuthInfraWiring;
import com.memecommerce.platform.wiring.LazyWiring;
import java.time.Clock;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public final class AuthRefreshWiring {
  private AuthRefreshWiring(){}
  private static final String USERS_TABLE =
      Optional.ofNullable(System.getenv("USERS_TABLE")).orElse("memeowhub-users");
  private static final LazyWiring<AuthRefreshApplicationServiceV1> cachedApplicationService =
      new LazyWiring<>(AuthRefreshWiring.class);
  private static final LazyWiring<AuthRefreshServiceV1> cachedService =
      new LazyWiring<>(AuthRefreshWiring.class);
  private static final LazyWiring<AuthRefreshRepositoryV1> cachedRepository =
      new LazyWiring<>(AuthRefreshWiring.class);
  private static final LazyWiring<AuthRefreshValidator> cachedValidator =
      new LazyWiring<>(AuthRefreshWiring.class);
  private static final LazyWiring<DynamoDbClient> cachedDdbClient =
      new LazyWiring<>(AuthRefreshWiring.class);

  public static AuthRefreshApplicationServiceV1 applicationService() {
    return cachedApplicationService.get(
        () -> {
          DynamoDbClient dynamoDbClient = ddbClient();
          return new AuthRefreshApplicationServiceImplV1(
              service(dynamoDbClient),
              SessionWiring.sessionQueryOutboundPort(dynamoDbClient),
              SessionWiring.sessionCommandOutboundPort(dynamoDbClient),
              Clock.systemUTC());
        });
  }

  public static AuthRefreshServiceV1 service(DynamoDbClient dynamoDbClient) {
    return cachedService.get(
        () -> {
          var env = AuthInfraWiring.envProvider();
          return new AuthRefreshServiceImplV1(
              env,
              AuthInfraWiring.envVarLoader(env),
              AuthInfraWiring.cognitoTokenClientImpl(),
              repository(dynamoDbClient));
        });
  }

  private static AuthRefreshRepositoryV1 repository(DynamoDbClient dynamoDbClient) {
    return cachedRepository.get(
        () -> new AuthRefreshRepositoryV1(dynamoDbClient, USERS_TABLE, validator()));
  }

  private static AuthRefreshValidator validator() {
    return cachedValidator.get(() -> new AuthRefreshValidator());
  }

  private static DynamoDbClient ddbClient() {
    return cachedDdbClient.get(() -> AwsDdbClients.ddbClient());
  }
}
