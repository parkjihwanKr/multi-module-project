package com.memecommerce.common.sessions.repository;

import com.memecommerce.common.sessions.entity.SessionConstants;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.enhanced.dynamodb.Expression;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeAction;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.AttributeValueUpdate;
import software.amazon.awssdk.services.dynamodb.model.DeleteItemRequest;
import software.amazon.awssdk.services.dynamodb.model.DynamoDbException;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.GetItemResponse;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;

public class SessionRepositoryImplV1 implements SessionRepositoryV1{

  private final DynamoDbClient ddb;
  private final String tableName;
  private final int defaultTtlSec;

  public SessionRepositoryImplV1() {
    this.ddb = DynamoDbClient.create();
    this.tableName = Optional.ofNullable(
        System.getenv(SessionConstants.DDB_TABLE_SESSIONS))
        .orElse(SessionConstants.MY_SESSION_TABLE);
    this.defaultTtlSec = Integer.parseInt(
        Optional.ofNullable(System.getenv(SessionConstants.ENV_SESSION_TTL_SEC))
            .orElse("86400"));
  }

  @Override
  public GetItemResponse getItem(String sessionId){
    return ddb.getItem(GetItemRequest.builder()
        .tableName(tableName)
        .key(Map.of("id", AttributeValue.builder().s(sessionId).build()))          // ★ id
        .consistentRead(true)
        .build());
  }

  @Override
  public void putItem(Map<String, AttributeValue> item){
    Expression notExistsThisKey = Expression.builder()
        .expression("attribute_not_exists(#pk) AND attribute_not_exists(#sk)")
        .expressionNames(Map.of("#pk", "userSub", "#sk", "sessionId"))
        .build();

    ddb.putItem(PutItemRequest.builder()
        .tableName(tableName)
        .item(item)
        .conditionExpression("attribute_not_exists(#id)")
        .expressionAttributeNames(Map.of("#id", "id"))
        .build());
  }

  public void updateItem(String sessionId, String newRefreshToken, Instant exp){
    ddb.updateItem(UpdateItemRequest.builder()
        .tableName(tableName)
        .key(Map.of("id", AttributeValue.builder().s(sessionId).build()))          // ★ id
        .attributeUpdates(Map.of(
            "refreshToken", AttributeValueUpdate.builder()
                .value(AttributeValue.builder().s(newRefreshToken).build())
                .action(AttributeAction.PUT).build(),
            "expiresAt", AttributeValueUpdate.builder()
                .value(AttributeValue.builder().n(Long.toString(exp.getEpochSecond())).build())
                .action(AttributeAction.PUT).build()
        ))
        .build());
  }

  @Override
  public void deleteItem(String sessionId){
    ddb.deleteItem(DeleteItemRequest.builder()
        .tableName(tableName)
        .key(Map.of("id", AttributeValue.builder().s(sessionId).build()))          // ★ id
        .build());
  }

  @Override
  public GetItemResponse getItemBySub(String userSub) {
    return ddb.getItem(GetItemRequest.builder()
        .tableName(tableName)
        .key(Map.of("sub", AttributeValue.builder().s(userSub).build()))
        .consistentRead(true)
        .build());
  }

  @Override
  public void upsertByUserSub(String userSub, String sessionId,
      String refreshToken, Instant expiresAt, Instant now) {
    requireNonBlank(userSub, "userSub");
    requireNonBlank(sessionId, "sessionId");
    Objects.requireNonNull(refreshToken, "refreshToken");
    Objects.requireNonNull(expiresAt, "expiresAt");
    Objects.requireNonNull(now, "now");

    long exp = expiresAt.getEpochSecond();
    long n   = now.getEpochSecond();

    Map<String, String> names = new HashMap<>();
    names.put("#sid", SessionConstants.A_SESSION_ID);
    names.put("#rt",  SessionConstants.A_REFRESH);
    names.put("#exp", SessionConstants.A_EXPIRES_AT);
    names.put("#ttl", SessionConstants.A_TTL);
    names.put("#ca",  SessionConstants.A_CREATED_AT);
    names.put("#ua",  SessionConstants.A_UPDATED_AT);

    Map<String, AttributeValue> values = new HashMap<>();
    values.put(":sid", s(sessionId));
    values.put(":rt",  s(refreshToken)); // ★ 가능하면 저장 전에 암호화/해시
    values.put(":exp", n(exp));
    values.put(":now", n(n));

    String update = "SET #sid = :sid, #rt = :rt, #exp = :exp, #ttl = :exp, " +
        "#ca = if_not_exists(#ca, :now), #ua = :now";

    try {
      ddb.updateItem(UpdateItemRequest.builder()
          .tableName(tableName)
          .key(Map.of(SessionConstants.A_USER_SUB, s(userSub)))
          .updateExpression(update)
          .expressionAttributeNames(names)
          .expressionAttributeValues(values)
          .build());
    } catch (DynamoDbException e) {
      var d = e.awsErrorDetails();
      String detail = String.format(
          "DDB error: code=%s status=%s msg=%s reqId=%s table=%s",
          d.errorCode(),
          d.sdkHttpResponse().statusCode(),
          d.errorMessage(),
          d.sdkHttpResponse().firstMatchingHeader("x-amzn-RequestId").orElse(""),
          tableName
      );
      throw new IllegalStateException("Upsert session failed for userSub=" + userSub + " :: " + detail, e);
    }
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
