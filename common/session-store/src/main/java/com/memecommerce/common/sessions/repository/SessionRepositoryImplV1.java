package com.memecommerce.common.sessions.repository;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import software.amazon.awssdk.enhanced.dynamodb.Expression;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeAction;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.AttributeValueUpdate;
import software.amazon.awssdk.services.dynamodb.model.DeleteItemRequest;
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
            System.getenv("DDB_TABLE_SESSIONS"))
        .orElse("memecommerce-sessions");
    this.defaultTtlSec
        = Integer.parseInt(
        Optional.ofNullable(
                System.getenv("SESSION_TTL_SEC"))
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
}
