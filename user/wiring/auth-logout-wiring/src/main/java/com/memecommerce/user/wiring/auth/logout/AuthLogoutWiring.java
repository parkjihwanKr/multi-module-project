package com.memecommerce.user.wiring.auth.logout;

import com.memecommerce.platform.aws.ddb.AwsDdbClients;
import com.memecommerce.session.wiring.SessionWiring;
import com.memecommerce.user.app.auth.logout.AuthLogoutApplicationServiceImplV1;
import com.memecommerce.user.auth.contract.app.AuthLogoutApplicationServiceV1;
import com.memecommerce.user.infra.auth.logout.service.AuthLogoutServiceImplV1;
import com.memecommerce.user.port.auth.logout.service.AuthLogoutServiceV1;
import com.memecommerce.user.wiring.auth.infra.AuthInfraWiring;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public final class AuthLogoutWiring {
  private AuthLogoutWiring(){}
  private static volatile AuthLogoutApplicationServiceV1 cachedApplicationService;
  private static volatile AuthLogoutServiceV1 cachedService;
  private static volatile DynamoDbClient cachedDdbClient;

  public static AuthLogoutApplicationServiceV1 applicationService(){
    AuthLogoutApplicationServiceV1 local = cachedApplicationService;
    if (local != null) {
      return local;
    }
    synchronized (AuthLogoutWiring.class) {
      if (cachedApplicationService == null) {
        DynamoDbClient dynamoDbClient = ddbClient();
        cachedApplicationService = new AuthLogoutApplicationServiceImplV1(
            service(),
            SessionWiring.sessionQueryOutboundPort(dynamoDbClient),
            SessionWiring.sessionCommandOutboundPort(dynamoDbClient)
        );
      }
      return cachedApplicationService;
    }
  }

  private static AuthLogoutServiceV1 service(){
    AuthLogoutServiceV1 local = cachedService;
    if (local != null) {
      return local;
    }
    synchronized (AuthLogoutWiring.class) {
      if (cachedService == null) {
        cachedService = new AuthLogoutServiceImplV1(
            AuthInfraWiring.envProvider(),
            AuthInfraWiring.cognitoTokenClientImpl()
        );
      }
      return cachedService;
    }
  }
  private static DynamoDbClient ddbClient() {
    DynamoDbClient local = cachedDdbClient;
    if (local != null) {
      return local;
    }
    synchronized (AuthLogoutWiring.class) {
      if (cachedDdbClient == null) {
        cachedDdbClient = AwsDdbClients.ddbClient();
      }
      return cachedDdbClient;
    }
  }
}
