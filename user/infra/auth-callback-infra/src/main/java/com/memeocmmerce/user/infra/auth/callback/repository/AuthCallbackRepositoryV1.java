package com.memeocmmerce.user.infra.auth.callback.repository;

import com.memecommerce.user.domain.entity.User;
import com.memecommerce.user.infra.ddb.mapper.UserRecordMapper;
import com.memecommerce.user.infra.ddb.support.UserRepositorySupport;
import com.memeocmmerce.user.infra.auth.callback.validator.AuthCallbackValidator;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.GetItemResponse;

public class AuthCallbackRepositoryV1 {
  private final DynamoDbClient dynamoDbClient;
  private final String table;
  private final AuthCallbackValidator validator;

  public AuthCallbackRepositoryV1(
      DynamoDbClient dynamoDbClient, String table, AuthCallbackValidator validator) {
    this.dynamoDbClient = UserRepositorySupport.requireDynamoDbClient(dynamoDbClient);
    this.table = UserRepositorySupport.requireTable(table);
    this.validator = validator;
  }

  public Optional<User> findBySub(String sub) {
    validator.validateSub(sub);

    GetItemRequest.Builder requestBuilder =
        GetItemRequest.builder()
            .tableName(table)
            .key(UserRepositorySupport.pk(sub));
    GetItemResponse response = dynamoDbClient.getItem(requestBuilder.build());

    if (!response.hasItem() || response.item().isEmpty()) {
      return Optional.empty();
    }

    return Optional.of(UserRecordMapper.toDomain(response.item()));
  }
}
