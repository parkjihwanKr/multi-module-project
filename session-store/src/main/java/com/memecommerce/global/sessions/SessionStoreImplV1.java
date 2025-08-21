package com.memecommerce.global.sessions;

import java.time.Instant;
import java.util.*;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeAction;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.AttributeValueUpdate;
import software.amazon.awssdk.services.dynamodb.model.DeleteItemRequest;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;

public class SessionStoreImplV1 implements SessionStoreV1 {

  private final DynamoDbClient ddb;
  private final String tableName;
  private final int defaultTtlSec;

  /*System.getenv() 보안상 문제 해결할 것*/
  public SessionStoreImplV1() {
    this.ddb = DynamoDbClient.create();
    this.tableName = Optional.ofNullable(
        System.getenv("DDB_TABLE_SESSIONS"))
        .orElse("memecommerce-sessions");
    this.defaultTtlSec
        = Integer.parseInt(
            Optional.ofNullable(
                System.getenv("SESSION_TTL_SEC"))
        .orElse("86400"));
  }

  @Override
  public Session create(String userSub, String refreshToken, int ttlSec) {
    String sessionId = UUID.randomUUID().toString();
    Instant now = Instant.now();
    Instant exp = now.plusSeconds(defaultTtlSec);

    // DynamoDB put
    Map<String, AttributeValue> item = new HashMap<>();
    item.put("id", AttributeValue.builder().s(sessionId).build());                  // ★ PK 일치
    item.put("userSub", AttributeValue.builder().s(parseSub(userSub)).build());
    item.put("refreshToken", AttributeValue.builder().s(refreshToken).build());
    item.put("createdAt", AttributeValue.builder().n(Long.toString(now.getEpochSecond())).build());
    item.put("expiresAt", AttributeValue.builder().n(Long.toString(exp.getEpochSecond())).build()); // ★ TTL 대상

    ddb.putItem(PutItemRequest.builder()
        .tableName(tableName)
        .item(item)
        .build());

    return new Session(
        sessionId, parseSub(userSub), refreshToken, now, exp);
  }

  // Secret Manager, SSM Paramter Store의 KMS Rotate 기능 추가
  @Override
  public Session rotate(String sessionId, String newRefreshToken, int ttlSec) {
    Instant now = Instant.now();
    Instant exp = now.plusSeconds(defaultTtlSec);

    Map<String, AttributeValueUpdate> updates = new HashMap<>();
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

    return new Session(sessionId, null, newRefreshToken, now, exp);
  }

  @Override
  public void revoke(String sessionId) {
    ddb.deleteItem(DeleteItemRequest.builder()
        .tableName(tableName)
        .key(Map.of("id", AttributeValue.builder().s(sessionId).build()))          // ★ id
        .build());
  }

  @Override
  public Optional<Session> findById(String sessionId) {
    var res = ddb.getItem(GetItemRequest.builder()
        .tableName(tableName)
        .key(Map.of("id", AttributeValue.builder().s(sessionId).build()))          // ★ id
        .consistentRead(true)
        .build());

    if (!res.hasItem() || res.item().isEmpty()) return Optional.empty();

    Map<String, AttributeValue> item = res.item();
    Instant created = Instant.ofEpochSecond(Long.parseLong(item.get("created_at").n()));
    Instant exp = Instant.ofEpochSecond(Long.parseLong(item.get("expires_at").n()));

    return Optional.of(new Session(
        sessionId,
        item.get("user_sub").s(),
        item.get("refresh_token").s(),
        created,
        exp
    ));
  }

  private String parseSub(String idToken) {
    return "unknown-sub";
  }
}
