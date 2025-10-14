package com.memecommerce.common.sessions.repository;

import com.memecommerce.common.sessions.constant.SessionConstants;
import com.memecommerce.common.sessions.entity.Session;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbTable;
import software.amazon.awssdk.enhanced.dynamodb.Expression;
import software.amazon.awssdk.enhanced.dynamodb.Key;
import software.amazon.awssdk.enhanced.dynamodb.TableSchema;
import software.amazon.awssdk.enhanced.dynamodb.model.DeleteItemEnhancedRequest;
import software.amazon.awssdk.enhanced.dynamodb.model.GetItemEnhancedRequest;
import software.amazon.awssdk.enhanced.dynamodb.model.Page;
import software.amazon.awssdk.enhanced.dynamodb.model.QueryConditional;
import software.amazon.awssdk.enhanced.dynamodb.model.QueryEnhancedRequest;
import software.amazon.awssdk.enhanced.dynamodb.model.UpdateItemEnhancedRequest;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public class SessionRepositoryImplV1 implements SessionRepositoryV1 {

  private final DynamoDbTable<Session> table;
  private final Duration ttl;

  public SessionRepositoryImplV1(
      DynamoDbEnhancedClient enh, String tableName, Duration ttl) {
    this.table = enh.table(tableName, TableSchema.fromBean(Session.class));
    this.ttl = ttl;
  }

  @Override
  public Optional<Session> get(String userSub, String sessionType) {
    requireNonBlank(userSub, SessionConstants.A_USER_SUB);
    requireNonBlank(sessionType, SessionConstants.WEB_PREFIX_SESSION_ID);
    Key key = initKey(userSub, sessionType);
    Session item = table.getItem(GetItemEnhancedRequest.builder()
        .key(key).consistentRead(true).build());
    return Optional.ofNullable(item);
  }

  @Override
  public Optional<Session> getById(String sessionId) {
    var index = table.index("sessionId-index");
    var req = QueryEnhancedRequest.builder()
        .queryConditional(QueryConditional.keyEqualTo(initGsiKey(sessionId)))
        .attributesToProject("userSub", "sessionType","refreshToken", "expiresAt")
        .limit(1)
        .build();

    for (Page<Session> p : index.query(req)) {
      if (!p.items().isEmpty()) return Optional.of(p.items().get(0));
    }
    return Optional.empty();
  }

  @Override
  public Session upsert(
      String userSub, String sessionType, String refreshToken,
      Instant expiresAt, Instant now) {
    long exp = expiresAt.getEpochSecond();
    long n   = now.getEpochSecond();
    String sessionId = UUID.randomUUID().toString();
    requireNonBlank(userSub, SessionConstants.A_USER_SUB);
    requireNonBlank(sessionType, SessionConstants.WEB_PREFIX_SESSION_ID);
    // ... 나머지는 기존 로직과 동일 (ttl, updatedAt 등) ...
    Session toUpdate = new Session();
    toUpdate.setUserSub(userSub);
    toUpdate.setSessionType(sessionType);
    toUpdate.setSessionId(sessionId);
    toUpdate.setRefreshToken(refreshToken);
    toUpdate.setExpiresAt(exp);
    toUpdate.setTtl(exp);
    toUpdate.setUpdatedAt(n);
    table.updateItem(UpdateItemEnhancedRequest.builder(Session.class)
        .item(toUpdate).ignoreNulls(true).build());
    return toUpdate;
  }

  @Override
  public Session updateTtl(
      String userSub, String sessionType, String expectedSessionId,
      Instant newExpiresAt, Instant now) {
    requireNonBlank(userSub, SessionConstants.A_USER_SUB);
    // 여기서 터짐
    requireNonBlank(sessionType, SessionConstants.WEB_PREFIX_SESSION_ID);

    long exp = newExpiresAt.getEpochSecond();
    long n   = now.getEpochSecond();

    // 키만 채운 모델 생성
    Session toUpdate = new Session();
    toUpdate.setUserSub(userSub);
    toUpdate.setSessionType(sessionType);

    // 갱신할 필드만 세팅
    toUpdate.setExpiresAt(exp);
    toUpdate.setTtl(exp);
    toUpdate.setUpdatedAt(n);
    // sessionId/refreshToken 은 유지(미설정) — ignoreNulls(true)로 보존

    // 조건식: sessionId = :sid 일 때만 업데이트
    Expression cond = Expression.builder()
        .expression("sessionId = :sid")
        .putExpressionValue(
            ":sid", AttributeValue.builder().s(expectedSessionId).build())
        .build();

    UpdateItemEnhancedRequest<Session> req = UpdateItemEnhancedRequest.builder(Session.class)
        .item(toUpdate)
        .ignoreNulls(true)
        .conditionExpression(cond)
        .build();

    return table.updateItem(req);
  }

  @Override
  public void delete(String userSub, String sessionType) {
    requireNonBlank(userSub, SessionConstants.A_USER_SUB);
    // TODO : 모바일 환경 미구현으로 인한 WEB_PREFIX 고정
    requireNonBlank(sessionType, SessionConstants.WEB_PREFIX_SESSION_ID);
    Key key = initKey(userSub, sessionType);
    table.deleteItem(DeleteItemEnhancedRequest.builder().key(key).build());
  }

  private static void requireNonBlank(String v, String name) {
    if (v == null || v.isBlank()) throw new IllegalArgumentException(name + " is required");
  }

  private Key initKey(String partitionKey, String sortKey){
    return Key.builder()
        .partitionValue(partitionKey)
        .sortValue(sortKey)
        .build();
  }

  private Key initGsiKey(String partitionKey){
    return Key.builder().partitionValue(partitionKey).build();
  }
}
