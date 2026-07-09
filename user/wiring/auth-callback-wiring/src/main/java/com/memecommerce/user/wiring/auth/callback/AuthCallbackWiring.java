package com.memecommerce.user.wiring.auth.callback;

import com.memecommerce.platform.aws.ddb.AwsDdbClients;
import com.memecommerce.session.wiring.SessionWiring;
import com.memecommerce.user.app.auth.callback.AuthCallbackApplicationServiceImplV1;
import com.memecommerce.user.auth.contract.app.AuthCallbackApplicationServiceV1;
import com.memecommerce.user.infra.ddb.generator.PubIdGeneratorImplV1;
import com.memecommerce.user.port.auth.callback.service.AuthCallbackServiceV1;
import com.memecommerce.user.wiring.auth.infra.AuthInfraWiring;
import com.memeocmmerce.user.infra.auth.callback.repository.AuthCallbackRepositoryV1;
import com.memeocmmerce.user.infra.auth.callback.service.AuthCallbackServiceImplV1;
import com.memeocmmerce.user.infra.auth.callback.validator.AuthCallbackValidator;
import java.time.Clock;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public final class AuthCallbackWiring {
  private AuthCallbackWiring(){}
  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static final String USERS_TABLE = Optional.ofNullable(System.getenv("USERS_TABLE"))
      .orElse("memeowhub-users");
  private static volatile AuthCallbackApplicationServiceV1 cachedApplicationService;
  private static volatile AuthCallbackServiceV1 cachedService;
  private static volatile AuthCallbackRepositoryV1 cachedRepository;
  private static volatile AuthCallbackValidator cachedValidator;
  private static volatile DynamoDbClient cachedDdbClient;
  private static volatile PubIdGeneratorImplV1 cachedPubIdGenerator;
  public static AuthCallbackApplicationServiceV1 applicationService(){
    AuthCallbackApplicationServiceV1 local = cachedApplicationService;
    if (local != null) return local;
    synchronized (AuthCallbackWiring.class) {
      if (cachedApplicationService == null) {
        DynamoDbClient dynamoDbClient = ddbClient();
        cachedApplicationService = new AuthCallbackApplicationServiceImplV1(
            service(dynamoDbClient),
            SessionWiring.sessionCommandOutboundPort(dynamoDbClient)
        );
      }
      return cachedApplicationService;
    }
  }

  private static AuthCallbackServiceV1 service(DynamoDbClient dynamoDbClient){
    AuthCallbackServiceV1 local = cachedService;
    if (local != null) return local;
    synchronized (AuthCallbackWiring.class) {
      if (cachedService == null) {
        cachedService = new AuthCallbackServiceImplV1(
            AuthInfraWiring.envProvider(),
            repository(dynamoDbClient),
            AuthInfraWiring.cognitoTokenClientImpl(),
            UTC_CLOCK,
            pubIdGenerator());
      }
      return cachedService;
    }
  }

  private static PubIdGeneratorImplV1 pubIdGenerator() {
    PubIdGeneratorImplV1 local = cachedPubIdGenerator;
    if (local != null) {
      return local;
    }

    synchronized (AuthCallbackWiring.class) {
      if (cachedPubIdGenerator == null) {
        cachedPubIdGenerator = new PubIdGeneratorImplV1();
      }
      return cachedPubIdGenerator;
    }
  }

  private static AuthCallbackRepositoryV1 repository(DynamoDbClient dynamoDbClient) {
    AuthCallbackRepositoryV1 local = cachedRepository;
    if (local != null) return local;
    synchronized (AuthCallbackWiring.class) {
      if (cachedRepository == null) {
        cachedRepository = new AuthCallbackRepositoryV1(
            dynamoDbClient, USERS_TABLE, validator()
        );
      }
      return cachedRepository;
    }
  }

  private static DynamoDbClient ddbClient() {
    DynamoDbClient local = cachedDdbClient;
    if (local != null) return local;
    synchronized (AuthCallbackWiring.class) {
      if (cachedDdbClient == null) {
        cachedDdbClient = AwsDdbClients.ddbClient();
      }
      return cachedDdbClient;
    }
  }

  private static AuthCallbackValidator validator() {
    AuthCallbackValidator local = cachedValidator;
    if (local != null) return local;
    synchronized (AuthCallbackWiring.class) {
      if (cachedValidator == null) {
        cachedValidator = new AuthCallbackValidator();
      }
      return cachedValidator;
    }
  }
}
