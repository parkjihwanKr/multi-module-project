package com.memecomerce.session.infra.repository;

import com.memecomerce.session.infra.constants.SessionDbConstants;
import com.memecomerce.session.infra.mapper.SessionRecordMapper;
import com.memecommerce.session.domain.entity.Session;
import com.memecommerce.session.domain.exception.SessionCustomException;
import com.memecommerce.session.domain.exception.SessionExceptionCode;
import com.memecommerce.session.domain.validator.SessionValidator;
import com.memecommerce.session.port.repository.SessionRepositoryV1;
import java.util.Map;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.DeleteItemRequest;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryResponse;

public class SessionRepositoryImplV1 implements SessionRepositoryV1 {

  private final DynamoDbClient dynamoDbClient;
  private final String tableName;
  private final SessionValidator validator;

  public SessionRepositoryImplV1(
      DynamoDbClient dynamoDbClient, String tableName, SessionValidator validator) {
    if (dynamoDbClient == null)
      throw new SessionCustomException(SessionExceptionCode.REQUIRED_DDB);
    if (tableName == null || tableName.isBlank())
      throw new SessionCustomException(SessionExceptionCode.REQUIRED_TABLE);

    this.dynamoDbClient = dynamoDbClient;
    this.tableName = tableName;
    this.validator = validator;
  }

  @Override
  public void create(Session session) {
    // 1) 세션 key 필수값 검증
    validator.requireKeys(session);

    try {
      // 2) 동일 userSub + sessionType 세션 중복 생성 방지
      dynamoDbClient.putItem(
          PutItemRequest.builder()
              .tableName(tableName)
              .item(SessionRecordMapper.toItem(session))
              .conditionExpression(SessionDbConstants.CONDITION_NOT_EXISTS_SESSION)
              .expressionAttributeNames(sessionKeyNames())
              .build());
    } catch (ConditionalCheckFailedException exists) {
      // 3) 조건 실패는 세션 중복으로 매핑
      throw new SessionCustomException(SessionExceptionCode.ALREADY_EXISTS);
    }
  }

  @Override
  public void upsert(Session session) {
    // 1) 세션 key 필수값 검증
    validator.requireKeys(session);

    // 2) refresh 흐름에서는 기존 key 기준으로 세션 정보를 덮어씀
    dynamoDbClient.putItem(
        PutItemRequest.builder()
            .tableName(tableName)
            .item(SessionRecordMapper.toItem(session))
            .build());
  }

  @Override
  public void revoke(String userSub, String sessionType) {
    // 1) 삭제 key 검증
    validator.validField(userSub, SessionDbConstants.USER_SUB);
    validator.validField(sessionType, SessionDbConstants.SESSION_TYPE);

    // 2) userSub + sessionType 기준으로 세션 삭제
    dynamoDbClient.deleteItem(
        DeleteItemRequest.builder()
            .tableName(tableName)
            .key(key(userSub, sessionType))
            .build());
  }

  @Override
  public Optional<Session> findById(String sessionId) {
    // 1) GSI 조회 key 검증
    validator.validField(sessionId, SessionDbConstants.SESSION_ID);

    // 2) sessionId-index 기준으로 단건 조회
    QueryResponse response =
        dynamoDbClient.query(
            QueryRequest.builder()
                .tableName(tableName)
                .indexName(SessionDbConstants.SESSION_ID_INDEX)
                .keyConditionExpression(SessionDbConstants.KEY_CONDITION_SESSION_ID)
                .expressionAttributeNames(
                    Map.of(SessionDbConstants.NAME_SESSION_ID, SessionDbConstants.SESSION_ID))
                .expressionAttributeValues(
                    Map.of(
                        SessionDbConstants.VALUE_SESSION_ID,
                        AttributeValue.fromS(sessionId)))
                .limit(1)
                .build());

    // 3) 조회 결과가 없으면 Optional.empty 반환
    if (!response.hasItems() || response.items().isEmpty()) {
      return Optional.empty();
    }

    // 4) DynamoDB item을 domain session으로 변환
    return Optional.of(SessionRecordMapper.toDomain(response.items().get(0)));
  }

  private static Map<String, AttributeValue> key(String userSub, String sessionType) {
    // PK=userSub, SK=sessionType
    return Map.of(
        SessionDbConstants.USER_SUB, AttributeValue.fromS(userSub),
        SessionDbConstants.SESSION_TYPE, AttributeValue.fromS(sessionType));
  }

  private static Map<String, String> sessionKeyNames() {
    // 조건식에서 사용하는 예약어 회피용 attribute name 매핑
    return Map.of(
        SessionDbConstants.NAME_USER_SUB, SessionDbConstants.USER_SUB,
        SessionDbConstants.NAME_SESSION_TYPE, SessionDbConstants.SESSION_TYPE);
  }
}
