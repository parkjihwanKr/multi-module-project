package com.memecommerce.user.wiring.export;

import com.memecommerce.platform.aws.ddb.AwsClients;
import com.memecommerce.user.infra.export.repository.UserQueryOutboundPortDdbImplV1;
import com.memecommerce.user.infra.export.service.UserQueryOutboundPortImplV1;
import com.memecommerce.user.infra.export.validator.UserOutboundValidator;
import com.memecommerce.user.port.export.service.UserQueryOutboundPortV1;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class UserExportWiring {
  private UserExportWiring(){}
  private static final String ENV_TABLE
      = Optional.ofNullable(System.getenv("USERS_TABLE"))
      .orElse("memeowhub-users");
  private static DynamoDbClient ddbClient() {
    return AwsClients.DDB;
  }
  private static volatile UserQueryOutboundPortV1 cachedPort;
  private static volatile UserQueryOutboundPortDdbImplV1 cachedOutboundDdbPort;
  private static volatile UserOutboundValidator cachedValidator;
  public static UserQueryOutboundPortV1 useOutboundPort(){
    UserQueryOutboundPortV1 local = cachedPort;
    if (local != null) return local;

    synchronized (UserExportWiring.class) {
      if (cachedPort == null) {
        cachedPort = new UserQueryOutboundPortImplV1(useOutboundPortDdb());
      }
      return cachedPort;
    }
  }

  public static UserQueryOutboundPortDdbImplV1 useOutboundPortDdb() {
    UserQueryOutboundPortDdbImplV1 local = cachedOutboundDdbPort;
    if (local != null)
      return local;

    synchronized (UserExportWiring.class) {
      if (cachedOutboundDdbPort == null) {
        cachedOutboundDdbPort
            = new UserQueryOutboundPortDdbImplV1(ddbClient(), ENV_TABLE, validator());
      }
      return cachedOutboundDdbPort;
    }
  }

  public static UserOutboundValidator validator() {
    UserOutboundValidator local = cachedValidator;
    if (local != null)
      return local;

    synchronized (UserExportWiring.class) {
      if (cachedValidator == null) {
        cachedValidator = new UserOutboundValidator();
      }
      return cachedValidator;
    }
  }
}
