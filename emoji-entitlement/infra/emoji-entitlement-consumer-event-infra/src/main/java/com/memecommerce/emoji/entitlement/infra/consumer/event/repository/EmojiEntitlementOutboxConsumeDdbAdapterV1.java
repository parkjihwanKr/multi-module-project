package com.memecommerce.emoji.entitlement.infra.consumer.event.repository;

import static com.memecommerce.emoji.entitlement.infra.ddb.constants.EmojiEntitlementOutboxDdbExpressions.CONDITION_PENDING;
import static com.memecommerce.emoji.entitlement.infra.ddb.constants.EmojiEntitlementOutboxDdbExpressions.CONDITION_PROCESSING;
import static com.memecommerce.emoji.entitlement.infra.ddb.constants.EmojiEntitlementOutboxDdbExpressions.UPDATE_DONE;
import static com.memecommerce.emoji.entitlement.infra.ddb.constants.EmojiEntitlementOutboxDdbExpressions.UPDATE_FAILED;
import static com.memecommerce.emoji.entitlement.infra.ddb.constants.EmojiEntitlementOutboxDdbExpressions.UPDATE_PROCESSING;
import static com.memecommerce.emoji.entitlement.infra.ddb.constants.EmojiEntitlementOutboxDdbTokens.NAME_ID;
import static com.memecommerce.emoji.entitlement.infra.ddb.constants.EmojiEntitlementOutboxDdbTokens.NAME_LAST_ERROR;
import static com.memecommerce.emoji.entitlement.infra.ddb.constants.EmojiEntitlementOutboxDdbTokens.NAME_STATUS;
import static com.memecommerce.emoji.entitlement.infra.ddb.constants.EmojiEntitlementOutboxDdbTokens.NAME_UPDATED_AT;
import static com.memecommerce.emoji.entitlement.infra.ddb.constants.EmojiEntitlementOutboxDdbTokens.VALUE_DONE;
import static com.memecommerce.emoji.entitlement.infra.ddb.constants.EmojiEntitlementOutboxDdbTokens.VALUE_ERROR;
import static com.memecommerce.emoji.entitlement.infra.ddb.constants.EmojiEntitlementOutboxDdbTokens.VALUE_FAILED;
import static com.memecommerce.emoji.entitlement.infra.ddb.constants.EmojiEntitlementOutboxDdbTokens.VALUE_NOW;
import static com.memecommerce.emoji.entitlement.infra.ddb.constants.EmojiEntitlementOutboxDdbTokens.VALUE_PENDING;
import static com.memecommerce.emoji.entitlement.infra.ddb.constants.EmojiEntitlementOutboxDdbTokens.VALUE_PROCESSING;
import static com.memecommerce.emoji.entitlement.infra.ddb.schema.EmojiEntitlementOutboxDdbSchema.FIELD_ID;
import static com.memecommerce.emoji.entitlement.infra.ddb.schema.EmojiEntitlementOutboxDdbSchema.FIELD_LAST_ERROR;
import static com.memecommerce.emoji.entitlement.infra.ddb.schema.EmojiEntitlementOutboxDdbSchema.FIELD_STATUS;
import static com.memecommerce.emoji.entitlement.infra.ddb.schema.EmojiEntitlementOutboxDdbSchema.FIELD_UPDATED_AT;

import com.memecommerce.emoji.entitlement.infra.ddb.support.EmojiEntitlementOutboxRepositorySupport;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;

public class EmojiEntitlementOutboxConsumeDdbAdapterV1 {
  private final DynamoDbClient dynamoDbClient;
  private final String tableName;

  public EmojiEntitlementOutboxConsumeDdbAdapterV1(DynamoDbClient dynamoDbClient, String tableName) {
    if (dynamoDbClient == null) {
      throw new IllegalArgumentException("dynamoDbClient is required");
    }
    if (tableName == null || tableName.isBlank()) {
      throw new IllegalArgumentException("tableName is required");
    }
    this.dynamoDbClient = dynamoDbClient;
    this.tableName = tableName;
  }

  public boolean markProcessingIfPending(String id, Instant now) {
    try {
      update(
          id,
          UPDATE_PROCESSING,
          CONDITION_PENDING,
          names(false),
          Map.of(
              VALUE_PROCESSING, s("PROCESSING"),
              VALUE_PENDING, s("PENDING"),
              VALUE_NOW, n(now)));
      return true;
    } catch (ConditionalCheckFailedException e) {
      return false;
    }
  }

  public void markDoneIfProcessing(String id, Instant now) {
    update(
        id,
        UPDATE_DONE,
        CONDITION_PROCESSING,
        names(false),
        Map.of(
            VALUE_DONE, s("DONE"),
            VALUE_PROCESSING, s("PROCESSING"),
            VALUE_NOW, n(now)));
  }

  public void markFailed(String id, String error, Instant now) {
    update(
        id,
        UPDATE_FAILED,
        "attribute_exists(#id)",
        names(true),
        Map.of(
            VALUE_FAILED, s("FAILED"),
            VALUE_ERROR, s(trimError(error)),
            VALUE_NOW, n(now)));
  }

  private void update(
      String id,
      String updateExpression,
      String conditionExpression,
      Map<String, String> names,
      Map<String, AttributeValue> values) {
    if (id == null || id.isBlank()) {
      throw new IllegalArgumentException("id is required");
    }
    dynamoDbClient.updateItem(
        UpdateItemRequest.builder()
            .tableName(tableName)
            .key(EmojiEntitlementOutboxRepositorySupport.pk(id))
            .updateExpression(updateExpression)
            .conditionExpression(conditionExpression)
            .expressionAttributeNames(names)
            .expressionAttributeValues(values)
            .build());
  }

  private Map<String, String> names(boolean includeError) {
    Map<String, String> names = new HashMap<>();
    names.put(NAME_ID, FIELD_ID);
    names.put(NAME_STATUS, FIELD_STATUS);
    names.put(NAME_UPDATED_AT, FIELD_UPDATED_AT);
    if (includeError) {
      names.put(NAME_LAST_ERROR, FIELD_LAST_ERROR);
    }
    return names;
  }

  private AttributeValue s(String value) {
    return AttributeValue.builder().s(value).build();
  }

  private AttributeValue n(Instant value) {
    if (value == null) {
      throw new IllegalArgumentException("now is required");
    }
    return AttributeValue.builder().n(Long.toString(value.toEpochMilli())).build();
  }

  private String trimError(String error) {
    if (error == null || error.isBlank()) {
      return "unknown";
    }
    return error.length() <= 500 ? error : error.substring(0, 500);
  }
}
