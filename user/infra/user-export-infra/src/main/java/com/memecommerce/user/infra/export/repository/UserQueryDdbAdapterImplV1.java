package com.memecommerce.user.infra.export.repository;

import com.memecommerce.user.domain.entity.User;
import com.memecommerce.user.infra.export.constants.UserExportDdbExpressions;
import com.memecommerce.user.infra.export.mapper.UserRoleQueryMapper;
import com.memecommerce.user.infra.ddb.constants.UserDdbSchema;
import com.memecommerce.user.infra.ddb.mapper.UserRecordMapper;
import com.memecommerce.user.infra.ddb.support.UserRepositorySupport;
import com.memecommerce.user.infra.export.validator.UserOutboundValidator;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.GetItemResponse;
import software.amazon.awssdk.services.dynamodb.model.QueryRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryResponse;

public class UserQueryDdbAdapterImplV1 {
  private final DynamoDbClient dynamoDbClient;
  private final String table;
  private final UserOutboundValidator validator;

  public UserQueryDdbAdapterImplV1(
      DynamoDbClient dynamoDbClient, String table, UserOutboundValidator validator) {
    this.dynamoDbClient = UserRepositorySupport.requireDynamoDbClient(dynamoDbClient);
    this.table = UserRepositorySupport.requireTable(table);
    this.validator = validator;
  }

  public Optional<User> findBySub(String sub) {
    validator.validateSub(sub);

    GetItemResponse response =
        dynamoDbClient.getItem(
            GetItemRequest.builder().consistentRead(true)
                .tableName(table)
                .key(UserRepositorySupport.pk(sub))
                .build());

    if (!response.hasItem() || response.item().isEmpty()) {
      return Optional.empty();
    }

    validateItem(response.item());
    return Optional.of(UserRecordMapper.toDomain(response.item()));
  }

  public List<User> findAllAdmin(String role) {
    validator.validateRole(role);

    List<User> users = new ArrayList<>();
    Map<String, AttributeValue> lastEvaluatedKey = null;

    do {
      QueryResponse response =
          dynamoDbClient.query(buildRoleQueryRequest(role, lastEvaluatedKey));

      for (Map<String, AttributeValue> item : response.items()) {
        validateItem(item);
        users.add(UserRecordMapper.toDomain(item));
      }

      lastEvaluatedKey = response.lastEvaluatedKey();
    } while (lastEvaluatedKey != null && !lastEvaluatedKey.isEmpty());

    return users;
  }

  public void validateItem(Map<String, AttributeValue> item){

  }

  private QueryRequest buildRoleQueryRequest(
      String role, Map<String, AttributeValue> exclusiveStartKey) {
    QueryRequest.Builder builder =
        QueryRequest.builder()
            .tableName(table)
            .indexName(UserDdbSchema.ROLE_INDEX)
            .keyConditionExpression(UserExportDdbExpressions.KEY_CONDITION_ROLE)
            .expressionAttributeNames(UserRoleQueryMapper.expressionAttributeNames())
            .expressionAttributeValues(UserRoleQueryMapper.buildRoleValues(role))
            .scanIndexForward(false);

    if (exclusiveStartKey != null && !exclusiveStartKey.isEmpty()) {
      builder.exclusiveStartKey(exclusiveStartKey);
    }

    return builder.build();
  }
}
