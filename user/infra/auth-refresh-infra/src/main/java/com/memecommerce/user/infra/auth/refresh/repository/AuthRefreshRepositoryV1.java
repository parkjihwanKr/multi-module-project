package com.memecommerce.user.infra.auth.refresh.repository;

import com.memecommerce.user.domain.entity.User;
import com.memecommerce.user.infra.auth.refresh.validator.AuthRefreshValidator;
import com.memecommerce.user.infra.ddb.mapper.UserRecordMapper;
import com.memecommerce.user.infra.ddb.support.UserRepositorySupport;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.GetItemResponse;

public class AuthRefreshRepositoryV1 {
  private final DynamoDbClient dynamoDdbClient;
  private final String table;
  private final AuthRefreshValidator validator;

  public AuthRefreshRepositoryV1(
      DynamoDbClient dynamoDdbClient, String table, AuthRefreshValidator validator) {
    this.dynamoDdbClient = dynamoDdbClient;
    this.table = table;
    this.validator = validator;
  }

  public Optional<User> findBySub(String sub) {
    validator.validateSub(sub);

    GetItemRequest.Builder requestBuilder =
        GetItemRequest.builder()
            .tableName(table)
            .key(UserRepositorySupport.pk(sub));

    GetItemResponse response = dynamoDdbClient.getItem(requestBuilder.build());

    if (!response.hasItem() || response.item().isEmpty()) {
      return Optional.empty();
    }

    return Optional.of(UserRecordMapper.toDomain(response.item()));
  }
}
