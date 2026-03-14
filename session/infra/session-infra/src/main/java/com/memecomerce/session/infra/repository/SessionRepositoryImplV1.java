package com.memecomerce.session.infra.repository;

import com.memecomerce.session.infra.constants.SessionConstants;
import com.memecommerce.session.domain.entity.Session;
import com.memecommerce.session.domain.exception.SessionCustomException;
import com.memecommerce.session.domain.exception.SessionExceptionCode;
import com.memecommerce.session.port.repository.SessionRepositoryV1;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbTable;
import software.amazon.awssdk.enhanced.dynamodb.Expression;
import software.amazon.awssdk.enhanced.dynamodb.Key;
import software.amazon.awssdk.enhanced.dynamodb.TableSchema;
import software.amazon.awssdk.enhanced.dynamodb.model.Page;
import software.amazon.awssdk.enhanced.dynamodb.model.PageIterable;
import software.amazon.awssdk.enhanced.dynamodb.model.PutItemEnhancedRequest;
import software.amazon.awssdk.enhanced.dynamodb.model.QueryConditional;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;

public class SessionRepositoryImplV1 implements SessionRepositoryV1 {
  private final DynamoDbTable<Session> table;
  public SessionRepositoryImplV1(DynamoDbEnhancedClient enhanced, String tableName) {
    if (enhanced == null)
      throw new SessionCustomException(SessionExceptionCode.REQUIRED_ENH_DDB);
    if (tableName == null || tableName.isBlank())
      throw new SessionCustomException(SessionExceptionCode.REQUIRED_TABLE);

    this.table = enhanced.table(tableName, TableSchema.fromImmutableClass(Session.class));
  }

  /**
   * 최초 생성 전용(create-only).
   * - 동일 (PK+SK)의 아이템이 이미 존재하면 ConditionalCheckFailedException 발생.
   * - (주의) PK만 체크해도, DynamoDB는 "동일 PK+SK 키"에 대해 조건식을 평가하므로
   *   다른 sessionType(SK) 아이템은 막지 않음.
   */
  @Override
  public void create(Session session) {
    requireKeys(session);

    Expression notExists = Expression.builder()
        .expression("attribute_not_exists(#pk)")
        .expressionNames(Map.of("#pk", SessionConstants.USER_SUB))
        .build();

    try {
      table.putItem(PutItemEnhancedRequest.builder(Session.class)
          .item(session)
          .conditionExpression(notExists)
          .build());
    } catch (ConditionalCheckFailedException exists) {
      throw new SessionCustomException(SessionExceptionCode.ALREADY_EXISTS);
    }
  }

  /**
   * Upsert 저장.
   * - 동일 (PK+SK)이면 덮어씀(갱신).
   * - 세션 touch/renew 흐름에 적합.
   */
  @Override
  public void upsert(Session session) {
    requireKeys(session);
    table.putItem(session);
  }

  @Override
  public void revoke(String userSub, String sessionType){
    // 1) 필수 필드 검증
    validField(userSub, "userSub");
    validField(sessionType, "sessionType");

    // 2) 삭제 요청
    table.deleteItem(initKey(userSub, sessionType));
  }

  @Override
  public Optional<Session> findById(String sessionId) {
    if (sessionId == null || sessionId.isBlank())
      throw new SessionCustomException(SessionExceptionCode.REQUIRED_FIELDS, "sessionId");

    PageIterable<Session> pages = (PageIterable<Session>)
        table.index(SessionConstants.SESSION_ID_INDEX).query(r -> r
        .queryConditional(
            QueryConditional.keyEqualTo(
                Key.builder()
                    .partitionValue(sessionId)
                    .build()))
        .limit(1));

    for (Page<Session> page : pages) {
      if (page.items() != null && !page.items().isEmpty()) {
        return Optional.of(page.items().get(0));
      }
    }

    return Optional.empty();
  }

  private static void requireKeys(Session s) {
    if (s == null) throw new SessionCustomException(SessionExceptionCode.NOT_FOUND);
    if (s.getUserSub() == null || s.getUserSub().isBlank())
      throw new SessionCustomException(SessionExceptionCode.REQUIRED_FIELDS, s.getUserSub());
    if (s.getSessionType() == null || s.getSessionType().isBlank())
      throw new SessionCustomException(SessionExceptionCode.REQUIRED_FIELDS, s.getSessionType());
  }

  private Key initKey(String partitionKey, String sortKey){
    return Key.builder().partitionValue(partitionKey).sortValue(sortKey).build();
  }

  private void validField(String field, String fieldName){
    if (field == null || field.isBlank())
      throw new SessionCustomException(SessionExceptionCode.REQUIRED_FIELDS, fieldName);
  }
}