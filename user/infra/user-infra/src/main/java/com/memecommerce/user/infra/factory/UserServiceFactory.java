package com.memecommerce.user.infra.factory;

import com.memecommerce.user.domain.repository.UserRepositoryV1;
import com.memecommerce.user.domain.service.UserServiceV1;
import com.memecommerce.user.infra.repository.UserRepositoryImplV1;
import com.memecommerce.user.infra.service.UserServiceImplV1;
import com.memecommerce.user.port.service.UserServiceV1;
import java.net.URI;
import java.util.Optional;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

/** Infra 조립 전용 Factory: 트리거/HTTP 어디서든 호출 가능 */
public final class UserServiceFactory {

  private static final String ENV_TABLE
      = Optional.ofNullable(System.getenv("USERS_TABLE"))
      .orElse("memecommerce-users");
  private static final String ENV_REGION
      = Optional.ofNullable(System.getenv("AWS_REGION"))
      .orElse("ap-northeast-2");
  private static final String ENV_ENDPOINT
      = System.getenv("DYNAMO_ENDPOINT");
  private static volatile UserServiceV1 SINGLETON;

  private UserServiceFactory() {}

  /**
   * 프로덕션/람다에서 주로 사용
   */
  public static UserServiceV1 fromEnv() {
    if (SINGLETON == null) {
      synchronized (UserServiceFactory.class) {
        if (SINGLETON == null) {
          SINGLETON = build(defaultEnhanced(), ENV_TABLE);
        }
      }
    }
    return SINGLETON;
  }

  /** 테스트/커스텀 조립용 */
  public static UserServiceV1 from(DynamoDbEnhancedClient enhanced, String tableName) {
    return build(enhanced, tableName);
  }

  private static UserServiceV1 build(DynamoDbEnhancedClient enhanced, String tableName) {
    UserRepositoryV1 repo = new UserRepositoryImplV1(enhanced, tableName);
    return new UserServiceImplV1(repo);
  }

  private static DynamoDbEnhancedClient defaultEnhanced() {
    var ddbBuilder = DynamoDbClient.builder()
        .region(Region.of(ENV_REGION))
        .credentialsProvider(DefaultCredentialsProvider.create());

    if (ENV_ENDPOINT != null && !ENV_ENDPOINT.isBlank()) {
      ddbBuilder.endpointOverride(URI.create(ENV_ENDPOINT)); // localstack/dynamodb-local
    }

    return DynamoDbEnhancedClient.builder()
        .dynamoDbClient(ddbBuilder.build())
        .build();
  }
}
