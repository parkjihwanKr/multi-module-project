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
    validator.requireKeys(session);

    try {
      dynamoDbClient.putItem(
          PutItemRequest.builder()
              .tableName(tableName)
              .item(SessionRecordMapper.toItem(session))
              .conditionExpression(SessionDbConstants.CONDITION_NOT_EXISTS_SESSION)
              .expressionAttributeNames(sessionKeyNames())
              .build());
    } catch (ConditionalCheckFailedException exists) {
      throw new SessionCustomException(SessionExceptionCode.ALREADY_EXISTS);
    }
  }

  @Override
  public void upsert(Session session) {
    validator.requireKeys(session);
    dynamoDbClient.putItem(
        PutItemRequest.builder()
            .tableName(tableName)
            .item(SessionRecordMapper.toItem(session))
            .build());
  }

  @Override
  public void revoke(String userSub, String sessionType) {
    validator.validField(userSub, SessionDbConstants.USER_SUB);
    validator.validField(sessionType, SessionDbConstants.SESSION_TYPE);

    dynamoDbClient.deleteItem(
        DeleteItemRequest.builder()
            .tableName(tableName)
            .key(key(userSub, sessionType))
            .build());
  }

  @Override
  public Optional<Session> findById(String sessionId) {
    validator.validField(sessionId, SessionDbConstants.SESSION_ID);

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

    if (!response.hasItems() || response.items().isEmpty()) {
      return Optional.empty();
    }

    return Optional.of(SessionRecordMapper.toDomain(response.items().get(0)));
  }

  private static Map<String, AttributeValue> key(String userSub, String sessionType) {
    return Map.of(
        SessionDbConstants.USER_SUB, AttributeValue.fromS(userSub),
        SessionDbConstants.SESSION_TYPE, AttributeValue.fromS(sessionType));
  }

  private static Map<String, String> sessionKeyNames() {
    return Map.of(
        SessionDbConstants.NAME_USER_SUB, SessionDbConstants.USER_SUB,
        SessionDbConstants.NAME_SESSION_TYPE, SessionDbConstants.SESSION_TYPE);
  }
}
