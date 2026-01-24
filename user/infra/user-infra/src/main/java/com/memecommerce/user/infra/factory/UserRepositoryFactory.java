package com.memecommerce.user.infra.factory;

import com.memecommerce.common.infra.aws.AwsClients;
import com.memecommerce.user.infra.repository.UserRepositoryImplV1;
import com.memecommerce.user.port.repository.UserRepositoryV1;
import java.util.Optional;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;

public class UserRepositoryFactory {
  private UserRepositoryFactory(){}
  private static final String ENV_TABLE
      = Optional.ofNullable(System.getenv("USERS_TABLE"))
      .orElse("memecommerce-users");
  private static volatile UserRepositoryV1 SINGLETON;
  private static DynamoDbEnhancedClient ddb() {
    return AwsClients.ENH;
  }
  public static UserRepositoryV1 fromEnv() {
    if (SINGLETON == null) {
      synchronized (UserRepositoryFactory.class) {
        if (SINGLETON == null) {
          SINGLETON = build(ddb(), ENV_TABLE);
        }
      }
    }
    return SINGLETON;
  }

  private static UserRepositoryV1 build(DynamoDbEnhancedClient ddb, String userTable) {
    return new UserRepositoryImplV1(ddb, userTable);
  }
}
