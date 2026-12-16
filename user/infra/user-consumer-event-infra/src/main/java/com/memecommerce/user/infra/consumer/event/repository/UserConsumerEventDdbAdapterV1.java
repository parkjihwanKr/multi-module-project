package com.memecommerce.user.infra.consumer.event.repository;

import java.time.Instant;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;

public class UserConsumerEventDdbAdapterV1 {
  private final DynamoDbClient dynamoDbClient;
  private final String table;

  public UserConsumerEventDdbAdapterV1(DynamoDbClient dynamoDbClient, String table) {
    this.dynamoDbClient = dynamoDbClient;
    this.table = table;
  }

  public void touchLogin(String userSub, Instant now) {
    if (userSub == null || userSub.isBlank()) {
      throw new IllegalArgumentException("userSub is required");
    }
    if (now == null) {
      throw new IllegalArgumentException("now is required");
    }

    AttributeValue timestamp = AttributeValue.fromN(Long.toString(now.toEpochMilli()));
    UpdateItemRequest request =
        UpdateItemRequest.builder()
            .tableName(table)
            .key(Map.of("sub", AttributeValue.fromS(userSub)))
            .updateExpression("SET #updatedAt = :now, #lastLoginAt = :now")
            .conditionExpression("attribute_exists(#sub)")
            .expressionAttributeNames(
                Map.of(
                    "#sub", "sub",
                    "#updatedAt", "updatedAt",
                    "#lastLoginAt", "lastLoginAt"))
            .expressionAttributeValues(Map.of(":now", timestamp))
            .build();

    dynamoDbClient.updateItem(request);
  }
}
