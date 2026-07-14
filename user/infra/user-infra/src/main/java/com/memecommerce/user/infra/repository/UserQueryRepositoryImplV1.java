package com.memecommerce.user.infra.repository;

import com.memecommerce.user.domain.entity.User;
import com.memecommerce.user.domain.exception.UserCustomException;
import com.memecommerce.user.domain.exception.UserExceptionCode;
import com.memecommerce.user.infra.constants.UserDdbExpressions;
import com.memecommerce.user.infra.constants.UserDdbTokens;
import com.memecommerce.user.infra.ddb.constants.UserDdbSchema;
import com.memecommerce.user.infra.ddb.mapper.UserRecordMapper;
import com.memecommerce.user.infra.ddb.support.UserRepositorySupport;
import com.memecommerce.user.infra.mapper.UserNicknameQueryMapper;
import com.memecommerce.user.infra.mapper.UserRoleQueryMapper;
import com.memecommerce.user.infra.validator.UserValidator;
import com.memecommerce.user.port.repository.UserQueryRepositoryV1;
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

public class UserQueryRepositoryImplV1 implements UserQueryRepositoryV1 {
  private static final String PROFILE_PROJECTION =
      String.join(
          ", ",
          UserDdbTokens.NAME_SUB,
          UserDdbTokens.NAME_NAME,
          UserDdbTokens.NAME_GENDER,
          UserDdbTokens.NAME_NICKNAME,
          UserDdbTokens.NAME_PHONE_NUMBER,
          UserDdbTokens.NAME_ADDRESS,
          UserDdbTokens.NAME_EMAIL,
          UserDdbTokens.NAME_ROLE);
  private static final Map<String, String> PROFILE_PROJECTION_NAMES =
      Map.of(
          UserDdbTokens.NAME_SUB, UserDdbSchema.FIELD_SUB,
          UserDdbTokens.NAME_NAME, UserDdbSchema.FIELD_NAME,
          UserDdbTokens.NAME_GENDER, UserDdbSchema.FIELD_GENDER,
          UserDdbTokens.NAME_NICKNAME, UserDdbSchema.FIELD_NICKNAME,
          UserDdbTokens.NAME_PHONE_NUMBER, UserDdbSchema.FIELD_PHONE_NUMBER,
          UserDdbTokens.NAME_ADDRESS, UserDdbSchema.FIELD_ADDRESS,
          UserDdbTokens.NAME_EMAIL, UserDdbSchema.FIELD_EMAIL,
          UserDdbTokens.NAME_ROLE, UserDdbSchema.FIELD_ROLE);

  private final DynamoDbClient dynamoDbClient;
  private final String table;
  private final UserValidator validator;

  public UserQueryRepositoryImplV1(
      DynamoDbClient dynamoDbClient, String table, UserValidator validator) {
    this.dynamoDbClient = UserRepositorySupport.requireDynamoDbClient(dynamoDbClient);
    this.table = UserRepositorySupport.requireTable(table);
    this.validator = validator;
  }

  @Override
  public Optional<User> findBySub(String sub) {
    return findBySub(sub, null);
  }

  @Override
  public Optional<User> findProfileBySub(String sub) {
    return findBySub(sub, PROFILE_PROJECTION);
  }

  private Optional<User> findBySub(String sub, String projectionExpression) {
    validator.validateSub(sub);

    GetItemRequest.Builder requestBuilder =
        GetItemRequest.builder()
            .tableName(table)
            .key(pk(sub));
    if (projectionExpression != null && !projectionExpression.isBlank()) {
      requestBuilder
          .projectionExpression(projectionExpression)
          .expressionAttributeNames(PROFILE_PROJECTION_NAMES);
    }

    GetItemResponse response = dynamoDbClient.getItem(requestBuilder.build());

    if (!response.hasItem() || response.item().isEmpty()) {
      return Optional.empty();
    }

    validateItem(response.item());
    return Optional.of(UserRecordMapper.toDomain(response.item()));
  }

  @Override
  public User getUser(String sub) {
    return findBySub(sub)
        .orElseThrow(() -> new UserCustomException(UserExceptionCode.NOT_FOUND));
  }

  @Override
  public String getNicknameBySubOrThrow(String sub) {
    User user = getUser(sub);
    String nickname = user.getNickname();

    if (nickname == null || nickname.isBlank()) {
      throw new UserCustomException(
          UserExceptionCode.REQUIRED_FILES,
          UserDdbSchema.FIELD_NICKNAME);
    }

    return nickname;
  }

  @Override
  public String getPubIdBySubOrThrow(String sub) {
    User user = getUser(sub);
    String pubId = user.getPubId();

    if (pubId == null || pubId.isBlank()) {
      throw new UserCustomException(
          UserExceptionCode.REQUIRED_FILES,
          UserDdbSchema.FIELD_PUB_ID);
    }

    return pubId;
  }

  @Override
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

  @Override
  public boolean isNicknameAvailable(String nickname) {
    validator.validateNickname(nickname);

    QueryResponse response =
        dynamoDbClient.query(
            QueryRequest.builder()
                .tableName(table)
                .indexName(UserDdbSchema.NICKNAME_INDEX)
                .keyConditionExpression(UserDdbExpressions.KEY_CONDITION_NICKNAME)
                .expressionAttributeNames(UserNicknameQueryMapper.expressionAttributeNames())
                .expressionAttributeValues(UserNicknameQueryMapper.buildNicknameValues(nickname))
                .limit(1)
                .build());

    return response.count() == 0;
  }

  private QueryRequest buildRoleQueryRequest(
      String role,
      Map<String, AttributeValue> exclusiveStartKey
  ) {
    QueryRequest.Builder builder =
        QueryRequest.builder()
            .tableName(table)
            .indexName(UserDdbSchema.ROLE_INDEX)
            .keyConditionExpression(UserDdbExpressions.KEY_CONDITION_ROLE)
            .expressionAttributeNames(UserRoleQueryMapper.expressionAttributeNames())
            .expressionAttributeValues(UserRoleQueryMapper.buildRoleValues(role))
            .scanIndexForward(false);

    if (exclusiveStartKey != null && !exclusiveStartKey.isEmpty()) {
      builder.exclusiveStartKey(exclusiveStartKey);
    }

    return builder.build();
  }

  private Map<String, AttributeValue> pk(String sub) {
    return Map.of(UserDdbSchema.FIELD_SUB, AttributeValue.fromS(sub));
  }

  private void validateItem(Map<String, AttributeValue> item) {
    if (item == null || item.isEmpty()) {
      throw new UserCustomException(UserExceptionCode.NOT_FOUND);
    }

    requireNonBlank(item, UserDdbSchema.FIELD_SUB);
  }

  private void requireNonBlank(Map<String, AttributeValue> item, String fieldName) {
    AttributeValue value = item.get(fieldName);

    if (value == null || value.s() == null || value.s().isBlank()) {
      throw new UserCustomException(UserExceptionCode.REQUIRED_FILES, fieldName);
    }
  }
}
