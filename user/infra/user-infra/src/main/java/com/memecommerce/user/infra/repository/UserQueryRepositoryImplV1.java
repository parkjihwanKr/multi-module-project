package com.memecommerce.user.infra.repository;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.user.domain.entity.User;
import com.memecommerce.user.domain.exception.UserCustomException;
import com.memecommerce.user.domain.exception.UserExceptionCode;
import com.memecommerce.user.infra.constants.UserDdbConstants;
import com.memecommerce.user.infra.mapper.UserRecordMapper;
import com.memecommerce.user.infra.mapper.UserRoleQueryMapper;
import com.memecommerce.user.infra.validator.UserAttributeValidator;
import com.memecommerce.user.infra.validator.UserValidator;
import com.memecommerce.user.port.repository.UserQueryRepositoryV1;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.GetItemResponse;
import software.amazon.awssdk.services.dynamodb.model.QueryRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryResponse;

@RequiredArgsConstructor
public class UserQueryRepositoryImplV1 implements UserQueryRepositoryV1 {
  private final DynamoDbClient dynamoDbClient;
  private final String table;
  private final ObjectMapper objectMapper;
  private final UserValidator validator;
  private final UserAttributeValidator attributeValidator;

  @Override
  public Optional<User> findBySub(String sub) {
    // 1) sub 검증
    validator.validateSub(sub);

    // 2) PK key 생성
    Map<String, AttributeValue> key =
        Map.of(UserDdbConstants.FIELD_SUB, AttributeValue.builder().s(sub).build());

    // 3) 단건 조회
    GetItemRequest request =
        GetItemRequest.builder()
            .tableName(table)
            .key(key)
            .build();

    GetItemResponse response = dynamoDbClient.getItem(request);
    if (!response.hasItem() || response.item().isEmpty()) {
      return Optional.empty();
    }

    // 4) Domain 변환
    return Optional.of(UserRecordMapper.toDomain(response.item()));
  }

  @Override
  public User getUser(String sub) {
    // 1) sub 검증
    validator.validateSub(sub);

    // 2) 사용자 단건 조회
    return findBySub(sub)
        .orElseThrow(() -> new UserCustomException(UserExceptionCode.NOT_FOUND));
  }

  @Override
  public String getNicknameBySubOrThrow(String sub) {
    // 1) sub 검증
    validator.validateSub(sub);

    // 2) 사용자 단건 조회
    User user = getUser(sub);

    // 3) nickname 검증
    String nickname = user.getNickname();
    if (nickname == null || nickname.isBlank()) {
      throw new UserCustomException(UserExceptionCode.REQUIRED_FILES, UserDdbConstants.FIELD_NICKNAME);
    }

    // 4) nickname 반환
    return nickname;
  }

  @Override
  public String getPubIdBySubOrThrow(String sub) {
    // 1) sub 검증
    validator.validateSub(sub);

    // 2) 사용자 단건 조회
    User user = getUser(sub);

    // 3) pubId 검증
    String pubId = user.getPubId();
    if (pubId == null || pubId.isBlank()) {
      throw new UserCustomException(UserExceptionCode.REQUIRED_FILES, UserDdbConstants.FIELD_PUB_ID);
    }

    // 4) pubId 반환
    return pubId;
  }

  @Override
  public List<User> findAllAdmin(String role) {
    // 1) role 검증
    validator.validateRole(role);

    // 2) RoleIndex 기준 query 구성
    QueryRequest request =
        QueryRequest.builder()
            .tableName(table)
            .indexName(UserDdbConstants.ROLE_INDEX)
            .keyConditionExpression(UserDdbConstants.KEY_CONDITION_ROLE)
            .expressionAttributeNames(UserRoleQueryMapper.expressionAttributeNames())
            .expressionAttributeValues(UserRoleQueryMapper.buildRoleValues(role))
            .scanIndexForward(false)
            .build();

    // 3) query 실행
    QueryResponse response = dynamoDbClient.query(request);

    // 4) item -> domain 변환
    return response.items().stream()
        .peek(attributeValidator::validateItem)
        .map(UserRecordMapper::toDomain)
        .toList();
  }
}
