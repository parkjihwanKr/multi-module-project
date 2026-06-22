package com.memecommerce.user.wiring.getmyinfo;

import com.memecommerce.user.app.getmyinfo.GetMyInfoApplicationServiceImplV1;
import com.memecommerce.user.contract.app.GetMyInfoApplicationServiceV1;
import com.memecommerce.user.export.repository.UserQueryRepositoryV1;
import com.memecommerce.user.infra.repository.UserQueryRepositoryImplV1;
import com.memecommerce.user.infra.validator.UserValidator;
import java.util.Optional;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public final class GetMyInfoWiring {
  private static final String USERS_TABLE = Optional.ofNullable(System.getenv("USERS_TABLE"))
      .orElse("memeowhub-users");
  private static final Region REGION = Region.of(
      Optional.ofNullable(System.getenv("AWS_REGION")).orElse("ap-northeast-2"));

  private GetMyInfoWiring() {}

  private static final class Holder {
    private static final UserValidator VALIDATOR = new UserValidator();
    private static final DynamoDbClient DDB_CLIENT = DynamoDbClient.builder()
        .region(REGION)
        .httpClientBuilder(UrlConnectionHttpClient.builder())
        .build();
    private static final UserQueryRepositoryV1 QUERY_REPOSITORY =
        new UserQueryRepositoryImplV1(DDB_CLIENT, USERS_TABLE, VALIDATOR);
    private static final GetMyInfoApplicationServiceV1 APPLICATION_SERVICE =
        new GetMyInfoApplicationServiceImplV1(QUERY_REPOSITORY);
  }

  public static GetMyInfoApplicationServiceV1 applicationService() {
    return Holder.APPLICATION_SERVICE;
  }
}
