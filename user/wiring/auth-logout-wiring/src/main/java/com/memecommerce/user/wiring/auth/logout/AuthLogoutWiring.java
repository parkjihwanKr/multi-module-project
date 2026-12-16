package com.memecommerce.user.wiring.auth.logout;

import com.memecommerce.platform.aws.ddb.AwsDdbClients;
import com.memecommerce.session.wiring.SessionWiring;
import com.memecommerce.user.app.auth.logout.AuthLogoutApplicationServiceImplV1;
import com.memecommerce.user.auth.contract.app.AuthLogoutApplicationServiceV1;
import com.memecommerce.user.infra.auth.logout.service.AuthLogoutServiceImplV1;
import com.memecommerce.user.port.auth.logout.service.AuthLogoutServiceV1;
import com.memecommerce.user.wiring.auth.infra.AuthInfraWiring;
import com.memecommerce.platform.wiring.LazyWiring;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public final class AuthLogoutWiring {
  private AuthLogoutWiring(){}

  private static final LazyWiring<AuthLogoutApplicationServiceV1> cachedApplicationService =
      new LazyWiring<>(AuthLogoutWiring.class);
  private static final LazyWiring<AuthLogoutServiceV1> cachedService =
      new LazyWiring<>(AuthLogoutWiring.class);
  private static final LazyWiring<DynamoDbClient> cachedDdbClient =
      new LazyWiring<>(AuthLogoutWiring.class);

  public static AuthLogoutApplicationServiceV1 applicationService() {
    return cachedApplicationService.get(
        () -> {
          DynamoDbClient dynamoDbClient = ddbClient();
          return new AuthLogoutApplicationServiceImplV1(
              service(),
              SessionWiring.sessionQueryOutboundPort(dynamoDbClient),
              SessionWiring.sessionCommandOutboundPort(dynamoDbClient));
        });
  }

  private static AuthLogoutServiceV1 service() {
    return cachedService.get(
        () ->
            new AuthLogoutServiceImplV1(
                AuthInfraWiring.envProvider(), AuthInfraWiring.cognitoTokenClientImpl()));
  }

  private static DynamoDbClient ddbClient() {
    return cachedDdbClient.get(() -> AwsDdbClients.ddbClient());
  }
}
