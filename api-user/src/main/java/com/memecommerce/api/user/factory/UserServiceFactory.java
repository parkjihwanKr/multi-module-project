package com.memecommerce.api.user.factory;

import com.memecommerce.api.user.service.UserServiceImplV1;
import com.memecommerce.api.user.service.UserServiceV1;
import com.memecommerce.domain.user.repository.UserRepositoryImplV1;
import com.memecommerce.domain.user.repository.UserRepositoryV1;
import java.util.Optional;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public final class UserServiceFactory {

  private static final String ENV_USER_TABLE = "USER_TABLE_NAME";
  private static final String DEFAULT_USER_TABLE = "memecommerce-users";
  private static final String ENV_AWS_REGION = "AWS_REGION";
  private static final String DEFAULT_REGION = "ap-northeast-2";

  private UserServiceFactory() {}

  public static UserServiceV1 fromEnv() {
    String tableName = Optional.ofNullable(System.getenv(ENV_USER_TABLE))
        .filter(s -> !s.isBlank()).orElse(DEFAULT_USER_TABLE);

    String regionId = Optional.ofNullable(System.getenv(ENV_AWS_REGION))
        .filter(s -> !s.isBlank()).orElse(DEFAULT_REGION);

    DynamoDbClient ddb = DynamoDbClient.builder()
        .region(Region.of(regionId))
        .build();

    DynamoDbEnhancedClient enhanced = DynamoDbEnhancedClient.builder()
        .dynamoDbClient(ddb)
        .build();

    UserRepositoryV1 repo = new UserRepositoryImplV1(enhanced, tableName);
    return new UserServiceImplV1(repo); // 서비스는 레포 하나만 받는 구조(현재 코드 기준) :contentReference[oaicite:2]{index=2}
  }

  /** 테스트나 커스텀 구성 용도 */
  public static UserServiceV1 from(DynamoDbEnhancedClient enhanced, String tableName) {
    return new UserServiceImplV1(new UserRepositoryImplV1(enhanced, tableName));
  }
}
