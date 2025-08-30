package com.memecommerce.common.sessions.repository;

import com.memecommerce.common.sessions.constant.SessionConstants;
import com.memecommerce.common.sessions.entity.SessionRecord;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbTable;
import software.amazon.awssdk.enhanced.dynamodb.Expression;
import software.amazon.awssdk.enhanced.dynamodb.Key;
import software.amazon.awssdk.enhanced.dynamodb.TableSchema;
import software.amazon.awssdk.enhanced.dynamodb.model.DeleteItemEnhancedRequest;
import software.amazon.awssdk.enhanced.dynamodb.model.GetItemEnhancedRequest;
import software.amazon.awssdk.enhanced.dynamodb.model.UpdateItemEnhancedRequest;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.DynamoDbException;

public class SessionRepositoryImplV1 implements SessionRepositoryV1 {

  private final DynamoDbTable<SessionRecord> table;
  private final Duration ttl;

  public SessionRepositoryImplV1(
      DynamoDbEnhancedClient enh, String tableName, Duration ttl) {
    this.table = enh.table(tableName, TableSchema.fromBean(SessionRecord.class));
    this.ttl = ttl;
  }

  @Override
  public Optional<SessionRecord> getByUserSub(String userSub) {
    String sessionId = SessionConstants.CURRENT_SESSION_ID;
    requireNonBlank(userSub, "userSub");

    Key key = initKey(userSub,sessionId);

    SessionRecord sessionRecord = table.getItem(
        GetItemEnhancedRequest.builder()
            .key(key)
            .consistentRead(true)
            .build());

    return Optional.ofNullable(sessionRecord);
  }

  @Override
  public void upsertByUserSub(
      String userSub, String refreshToken,
      Instant expiresAt, Instant now) {

    String sessionId = SessionConstants.CURRENT_SESSION_ID;
    long exp = expiresAt.getEpochSecond();
    long n   = now.getEpochSecond();

    requireNonBlank(userSub, SessionConstants.A_USER_SUB);
    requireNonBlank(sessionId, SessionConstants.SESSION_ID);
    Objects.requireNonNull(refreshToken, SessionConstants.A_REFRESH);
    Objects.requireNonNull(expiresAt, SessionConstants.A_EXPIRES_AT);
    Objects.requireNonNull(now, "now");

    // Key init
    Key key = initKey(userSub,sessionId);

    Map<String, String> names = new HashMap<>();
    names.put("#rt",  SessionConstants.A_REFRESH);
    names.put("#exp", SessionConstants.A_EXPIRES_AT);
    names.put("#ttl", SessionConstants.A_TTL);          // DynamoDB TTL 속성 (콘솔/IaC와 동일해야 함)
    names.put("#ca",  SessionConstants.A_CREATED_AT);
    names.put("#ua",  SessionConstants.A_UPDATED_AT);

    // 해당 Map<String, Attribute> Value에는 무조건 필드만
    Map<String, AttributeValue> values = new HashMap<>();
    values.put(":rt",  s(refreshToken));
    values.put(":exp", n(exp));
    values.put(":now", n(n));

    // createdAt은 최초 한 번, 나머지는 매번 갱신
    // update 내역에 key은 수정 될 수 없음으로 제거
    String update = "SET #rt = :rt, #exp = :exp, #ttl = :exp, "
        + "#ca = if_not_exists(#ca, :now), #ua = :now";

    Expression updateExpr = Expression.builder()
        .expression(update)
        .expressionNames(names)
        .expressionValues(values)
        .build();

    SessionRecord toUpdate = new SessionRecord();
    toUpdate.setUserSub(userSub);     // PK
    toUpdate.setSessionId(sessionId); // SK
    toUpdate.setRefreshToken(refreshToken);
    toUpdate.setExpiresAt(exp);
    toUpdate.setTtl(exp);
    toUpdate.setUpdatedAt(n);

    try {
      var req = UpdateItemEnhancedRequest.builder(SessionRecord.class)
          .item(toUpdate)
          .ignoreNulls(true)
          .build();
      table.updateItem(req);
    } catch (DynamoDbException e) {
      var d = e.awsErrorDetails();
      String detail = String.format(
          "DDB error: code=%s status=%s msg=%s",
          d.errorCode(),
          d.sdkHttpResponse().statusCode(),
          d.errorMessage());

      throw new IllegalStateException("Upsert session failed for userSub=" + userSub + " :: " + detail, e);
    }
  }

  @Override
  public void deleteByUserSub(String userSub) {
    String sessionId = SessionConstants.CURRENT_SESSION_ID;
    requireNonBlank(userSub, SessionConstants.A_USER_SUB);

    Key key = initKey(userSub, sessionId);

    table.deleteItem(DeleteItemEnhancedRequest.builder()
        .key(key)
        .build());
  }

  private static void requireNonBlank(String v, String name) {
    if (v == null || v.isBlank()) throw new IllegalArgumentException(name + " is required");
  }

  // utils로 분리할까 고민 중
  // DynamoDB String helper
  private static AttributeValue s(String v) {
    return AttributeValue.builder().s(v).build();
  }
  // DynamoDB Number helper
  private static AttributeValue n(long v) {
    return AttributeValue.builder().n(Long.toString(v)).build();
  }

  private Key initKey(String partitionKey, String sortKey){
    return Key.builder()
        .partitionValue(partitionKey)
        .sortValue(sortKey)
        .build();
  }
}
