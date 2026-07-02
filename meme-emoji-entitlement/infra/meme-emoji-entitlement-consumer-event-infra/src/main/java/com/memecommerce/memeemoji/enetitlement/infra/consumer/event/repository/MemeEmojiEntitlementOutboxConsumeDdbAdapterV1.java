package com.memecommerce.memeemoji.enetitlement.infra.consumer.event.repository;

import com.memecommerce.memeemoji.enetitlement.infra.ddb.constants.MemeEmojiEntitlementOutboxDdbExpressions;
import com.memecommerce.memeemoji.enetitlement.infra.ddb.constants.MemeEmojiEntitlementOutboxDdbTokens;
import com.memecommerce.memeemoji.enetitlement.infra.ddb.schema.MemeEmojiEntitlementOutboxDdbSchema;
import com.memecommerce.memeemoji.enetitlement.infra.ddb.support.MemeEmojiEntitlementRepositorySupport;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;

public class MemeEmojiEntitlementOutboxConsumeDdbAdapterV1 {
  private final DynamoDbClient dynamoDbClient;
  private final String tableName;

  public MemeEmojiEntitlementOutboxConsumeDdbAdapterV1(DynamoDbClient dynamoDbClient, String tableName) {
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
          MemeEmojiEntitlementOutboxDdbExpressions.UPDATE_PROCESSING,
          MemeEmojiEntitlementOutboxDdbExpressions.CONDITION_PENDING,
          names(false),
          Map.of(
              MemeEmojiEntitlementOutboxDdbTokens.VALUE_PROCESSING, s("PROCESSING"),
              MemeEmojiEntitlementOutboxDdbTokens.VALUE_PENDING, s("PENDING"),
              MemeEmojiEntitlementOutboxDdbTokens.VALUE_NOW, n(now)));
      return true;
    } catch (ConditionalCheckFailedException e) {
      return false;
    }
  }

  public void markDoneIfProcessing(String id, Instant now) {
    update(
        id,
        MemeEmojiEntitlementOutboxDdbExpressions.UPDATE_DONE,
        MemeEmojiEntitlementOutboxDdbExpressions.CONDITION_PROCESSING,
        names(false),
        Map.of(
            MemeEmojiEntitlementOutboxDdbTokens.VALUE_DONE, s("DONE"),
            MemeEmojiEntitlementOutboxDdbTokens.VALUE_PROCESSING, s("PROCESSING"),
            MemeEmojiEntitlementOutboxDdbTokens.VALUE_NOW, n(now)));
  }

  public void markFailed(String id, String error, Instant now) {
    update(
        id,
        MemeEmojiEntitlementOutboxDdbExpressions.UPDATE_FAILED,
        "attribute_exists(#id)",
        names(true),
        Map.of(
            MemeEmojiEntitlementOutboxDdbTokens.VALUE_FAILED, s("FAILED"),
            MemeEmojiEntitlementOutboxDdbTokens.VALUE_ERROR, s(trimError(error)),
            MemeEmojiEntitlementOutboxDdbTokens.VALUE_NOW, n(now)));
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
            .key(MemeEmojiEntitlementRepositorySupport.outboxPk(id))
            .updateExpression(updateExpression)
            .conditionExpression(conditionExpression)
            .expressionAttributeNames(names)
            .expressionAttributeValues(values)
            .build());
  }

  private Map<String, String> names(boolean includeError) {
    Map<String, String> names = new HashMap<>();
    names.put(MemeEmojiEntitlementOutboxDdbTokens.NAME_ID, MemeEmojiEntitlementOutboxDdbSchema.FIELD_ID);
    names.put(MemeEmojiEntitlementOutboxDdbTokens.NAME_STATUS, MemeEmojiEntitlementOutboxDdbSchema.FIELD_STATUS);
    names.put(MemeEmojiEntitlementOutboxDdbTokens.NAME_UPDATED_AT, MemeEmojiEntitlementOutboxDdbSchema.FIELD_UPDATED_AT);
    if (includeError) {
      names.put(MemeEmojiEntitlementOutboxDdbTokens.NAME_LAST_ERROR, MemeEmojiEntitlementOutboxDdbSchema.FIELD_LAST_ERROR);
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
