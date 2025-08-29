package com.memecommerce.common.sessions.repository;

import com.memecommerce.common.sessions.constant.SessionConstants;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.DeleteItemRequest;
import software.amazon.awssdk.services.dynamodb.model.DynamoDbException;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.GetItemResponse;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;

public class SessionRepositoryImplV1 implements SessionRepositoryV1 {

  private final DynamoDbClient ddb;
  private final String tableName;

  public SessionRepositoryImplV1() {
    this.ddb = DynamoDbClient.create();
    this.tableName = Optional.ofNullable(System.getenv(SessionConstants.DDB_TABLE_SESSIONS))
        .orElse(SessionConstants.MY_SESSION_TABLE);
  }

  @Override
  public GetItemResponse getByUserSub(String userSub) {
    String sessionId = SessionConstants.CURRENT_SESSION_ID;
    requireNonBlank(userSub, "userSub");
    return ddb.getItem(GetItemRequest.builder()
        .tableName(tableName)
        .key(Map.of(
            SessionConstants.A_USER_SUB, s(userSub),
            SessionConstants.A_SESSION_ID, s(sessionId)
        ))
        .consistentRead(true)
        .build());
  }

  @Override
  public void upsertByUserSub(
      String userSub, String refreshToken,
      Instant expiresAt, Instant now) {
    String sessionId = SessionConstants.CURRENT_SESSION_ID;
    requireNonBlank(userSub, SessionConstants.A_USER_SUB);
    requireNonBlank(sessionId, SessionConstants.SESSION_ID);
    Objects.requireNonNull(refreshToken, SessionConstants.A_REFRESH);
    Objects.requireNonNull(expiresAt, SessionConstants.A_EXPIRES_AT);
    Objects.requireNonNull(now, "now");

    long exp = expiresAt.getEpochSecond();
    long n   = now.getEpochSecond();

    Map<String, String> names = new HashMap<>();
    names.put("#sid", SessionConstants.A_SESSION_ID);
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

    try {
      ddb.updateItem(UpdateItemRequest.builder()
          .tableName(tableName)
          .key(Map.of(
              SessionConstants.A_USER_SUB, s(userSub),
              SessionConstants.A_SESSION_ID, s(sessionId)
          ))
          .updateExpression(update)
          .expressionAttributeNames(names)
          .expressionAttributeValues(values)
          .build());
    } catch (DynamoDbException e) {
      var d = e.awsErrorDetails();
      String detail = String.format(
          "DDB error: code=%s status=%s msg=%s table=%s",
          d.errorCode(),
          d.sdkHttpResponse().statusCode(),
          d.errorMessage(),
          tableName
      );
      throw new IllegalStateException("Upsert session failed for userSub=" + userSub + " :: " + detail, e);
    }
  }

  @Override
  public void deleteByUserSub(String userSub) {
    String sessionId = SessionConstants.CURRENT_SESSION_ID;
    requireNonBlank(userSub, SessionConstants.A_USER_SUB);
    ddb.deleteItem(DeleteItemRequest.builder()
        .tableName(tableName)
        .key(Map.of(
            SessionConstants.A_USER_SUB, s(userSub),
            SessionConstants.A_SESSION_ID, s(sessionId)
        ))
        .build());
  }

  private static void requireNonBlank(String v, String name) {
    if (v == null || v.isBlank()) throw new IllegalArgumentException(name + " is required");
  }
  private static AttributeValue s(String v) {
    return AttributeValue.builder().s(v).build();
  }
  private static AttributeValue n(long v) {
    return AttributeValue.builder().n(Long.toString(v)).build();
  }
}
