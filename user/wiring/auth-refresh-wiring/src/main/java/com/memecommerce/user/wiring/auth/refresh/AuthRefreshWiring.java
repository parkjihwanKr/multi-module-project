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
import java.time.Clock;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public final class AuthRefreshWiring {
  private AuthRefreshWiring(){}
  private static final String USERS_TABLE =
      Optional.ofNullable(System.getenv("USERS_TABLE")).orElse("memeowhub-users");
  private static volatile AuthRefreshApplicationServiceV1 cachedApplicationService;
  private static volatile AuthRefreshServiceV1 cachedService;
  private static volatile AuthRefreshRepositoryV1 cachedRepository;
  private static volatile AuthRefreshValidator cachedValidator;
  private static volatile DynamoDbClient cachedDdbClient;

  public static AuthRefreshApplicationServiceV1 applicationService(){
    AuthRefreshApplicationServiceV1 local = cachedApplicationService;
    if (local != null) {
      return local;
    }
    synchronized (AuthRefreshWiring.class) {
      if (cachedApplicationService == null) {
        DynamoDbClient dynamoDbClient = ddbClient();
        cachedApplicationService = new AuthRefreshApplicationServiceImplV1(
            service(dynamoDbClient),
            SessionWiring.sessionQueryOutboundPort(dynamoDbClient),
            SessionWiring.sessionCommandOutboundPort(dynamoDbClient),
            Clock.systemUTC()
        );
      }
      return cachedApplicationService;
    }
  }

  private static AuthRefreshServiceV1 service(DynamoDbClient dynamoDbClient){
    AuthRefreshServiceV1 local = cachedService;
    if (local != null) {
      return local;
    }
    synchronized (AuthRefreshWiring.class) {
      var env = AuthInfraWiring.envProvider();
      if (cachedService == null) {
        cachedService = new AuthRefreshServiceImplV1(
            env,
            AuthInfraWiring.envVarLoader(env),
            AuthInfraWiring.cognitoTokenClientImpl(),
            repository(dynamoDbClient)
        );
      }
      return cachedService;
    }
  }

  private static AuthRefreshRepositoryV1 repository(DynamoDbClient dynamoDbClient){
    AuthRefreshRepositoryV1 local = cachedRepository;
    if (local != null) {
      return local;
    }
    synchronized (AuthRefreshWiring.class) {
      if (cachedRepository == null) {
        cachedRepository = new AuthRefreshRepositoryV1(dynamoDbClient, USERS_TABLE, validator());
      }
      return cachedRepository;
    }
  }

  private static AuthRefreshValidator validator(){
    AuthRefreshValidator local = cachedValidator;
    if (local != null) {
      return local;
    }
    synchronized (AuthRefreshWiring.class) {
      if (cachedValidator == null) {
        cachedValidator = new AuthRefreshValidator();
      }
      return cachedValidator;
    }
  }

  private static DynamoDbClient ddbClient() {
    DynamoDbClient local = cachedDdbClient;
    if (local != null) {
      return local;
    }
    synchronized (AuthRefreshWiring.class) {
      if (cachedDdbClient == null) {
        cachedDdbClient = AwsDdbClients.ddbClient();
      }
      return cachedDdbClient;
    }
  }

}
