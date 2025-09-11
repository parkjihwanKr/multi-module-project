package com.memecommerce.common.sessions.repository;

import com.memecommerce.common.sessions.constant.SessionConstants;
import com.memecommerce.common.sessions.entity.Session;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbTable;
import software.amazon.awssdk.enhanced.dynamodb.Key;
import software.amazon.awssdk.enhanced.dynamodb.TableSchema;
import software.amazon.awssdk.enhanced.dynamodb.model.DeleteItemEnhancedRequest;
import software.amazon.awssdk.enhanced.dynamodb.model.GetItemEnhancedRequest;
import software.amazon.awssdk.enhanced.dynamodb.model.UpdateItemEnhancedRequest;

public class SessionRepositoryImplV1 implements SessionRepositoryV1 {

  private final DynamoDbTable<Session> table;
  private final Duration ttl;

  public SessionRepositoryImplV1(
      DynamoDbEnhancedClient enh, String tableName, Duration ttl) {
    this.table = enh.table(tableName, TableSchema.fromBean(Session.class));
    this.ttl = ttl;
  }

  @Override
  public Optional<Session> get(String userSub, String sessionId) {
    requireNonBlank(userSub, SessionConstants.A_USER_SUB);
    requireNonBlank(sessionId, SessionConstants.A_SESSION_ID);
    Key key = initKey(userSub, sessionId);
    Session item = table.getItem(GetItemEnhancedRequest.builder()
        .key(key).consistentRead(true).build());
    return Optional.ofNullable(item);
  }

  @Override
  public void upsert(String userSub, String sessionId, String refreshToken,
      Instant expiresAt, Instant now) {
    long exp = expiresAt.getEpochSecond();
    long n   = now.getEpochSecond();
    requireNonBlank(userSub, SessionConstants.A_USER_SUB);
    requireNonBlank(sessionId, SessionConstants.A_SESSION_ID);
    // ... 나머지는 기존 로직과 동일 (ttl, updatedAt 등) ...
    Session toUpdate = new Session();
    toUpdate.setUserSub(userSub);
    toUpdate.setSessionId(sessionId);
    toUpdate.setRefreshToken(refreshToken);
    toUpdate.setExpiresAt(exp);
    toUpdate.setTtl(exp);
    toUpdate.setUpdatedAt(n);
    table.updateItem(UpdateItemEnhancedRequest.builder(Session.class)
        .item(toUpdate).ignoreNulls(true).build());
  }

  @Override
  public void delete(String userSub, String sessionId) {
    requireNonBlank(userSub, SessionConstants.A_USER_SUB);
    requireNonBlank(sessionId, SessionConstants.A_SESSION_ID);
    Key key = initKey(userSub, sessionId);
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
}
