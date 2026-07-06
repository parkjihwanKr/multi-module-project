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

import com.memecommerce.emoji.entitlement.domain.entity.EmojiEntitlement;
import com.memecommerce.emoji.entitlement.domain.entity.EmojiEntitlementStatus;
import com.memecommerce.emoji.entitlement.infra.ddb.constants.EmojiEntitlementDdbExpressions;
import com.memecommerce.emoji.entitlement.infra.ddb.constants.EmojiEntitlementDdbTokens;
import com.memecommerce.emoji.entitlement.infra.ddb.schema.EmojiEntitlementDdbSchema;
import com.memecommerce.emoji.entitlement.infra.ddb.support.EmojiEntitlementOutboxRepositorySupport;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;
import software.amazon.awssdk.services.dynamodb.model.ReturnValue;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;

public class EmojiEntitlementOutboxConsumeDdbAdapterV1 {
  private final DynamoDbClient dynamoDbClient;
  private final String entitlementTable;
  private final String outboxTable;

  public EmojiEntitlementOutboxConsumeDdbAdapterV1(
      DynamoDbClient dynamoDbClient, String entitlementTable, String outboxTable) {
    this.dynamoDbClient = EmojiEntitlementOutboxRepositorySupport.requireDynamoDbClient(dynamoDbClient);
    this.entitlementTable = EmojiEntitlementOutboxRepositorySupport.requireTable(entitlementTable);
    this.outboxTable = EmojiEntitlementOutboxRepositorySupport.requireTable(outboxTable);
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
  public void create(EmojiEntitlement entitlement){

    PutItemRequest request =
        PutItemRequest.builder()
            .tableName(entitlementTable)
            .item(toItem(entitlement))
            .conditionExpression(EmojiEntitlementDdbExpressions.conditionCreateIdempotent())
            .expressionAttributeNames(createExpressionAttributeNames())
            .expressionAttributeValues(createExpressionAttributeValues(entitlement))
            .build();

    dynamoDbClient.putItem(request);
  }

  public void markRefunding(
      String orderId, String userSub,
      String refundReason, String refundIdempotencyKey){
    Instant now = Instant.now();
    dynamoDbClient.updateItem(
        UpdateItemRequest.builder()
            .tableName(entitlementTable)
            .key(Map.of(
                EmojiEntitlementDdbSchema.FIELD_ID,
                AttributeValue.fromS(EmojiEntitlement.idOf(orderId))))
            .updateExpression(EmojiEntitlementDdbExpressions.updateMarkRefunding())
            .conditionExpression(EmojiEntitlementDdbExpressions.conditionCanMarkRefunding())
            .expressionAttributeNames(refundingExpressionNames())
            .expressionAttributeValues(
                refundExpressionValues(
                    requireNonBlank("userSub", userSub),
                    requireNonBlank("refundReason", refundReason),
                    requireNonBlank("refundIdempotencyKey", refundIdempotencyKey),
                    now,
                    EmojiEntitlementStatus.REFUNDING))
            .returnValues(ReturnValue.ALL_NEW)
            .build());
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
            .tableName(outboxTable)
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

  private static Map<String, AttributeValue> toItem(EmojiEntitlement entitlement) {
    Map<String, AttributeValue> item = new HashMap<>();
    putS(item, EmojiEntitlementDdbSchema.FIELD_ID, entitlement.getId());
    putS(item, EmojiEntitlementDdbSchema.FIELD_USER_SUB, entitlement.getUserSub());
    putS(
        item,
        EmojiEntitlementDdbSchema.FIELD_USER_SUB_STATUS,
        EmojiEntitlement.userSubStatusOf(entitlement.getUserSub(), entitlement.getStatus()));
    putS(item, EmojiEntitlementDdbSchema.FIELD_EMOJI_PACK_ID, entitlement.getEmojiPackId());
    putS(item, EmojiEntitlementDdbSchema.FIELD_ORDER_ID, entitlement.getOrderId());
    putS(item, EmojiEntitlementDdbSchema.FIELD_PAYMENT_ID, entitlement.getPaymentId());
    putS(item, EmojiEntitlementDdbSchema.FIELD_STATUS, entitlement.getStatus().getCode());
    putInstant(item, EmojiEntitlementDdbSchema.FIELD_PURCHASED_AT, entitlement.getPurchasedAt());
    putInstant(
        item,
        EmojiEntitlementDdbSchema.FIELD_REFUND_REQUESTED_AT,
        entitlement.getRefundRequestedAt());
    putInstant(item, EmojiEntitlementDdbSchema.FIELD_REFUNDED_AT, entitlement.getRefundedAt());
    if (entitlement.getEmojiPackRefundReason() != null) {
      putS(
          item,
          EmojiEntitlementDdbSchema.FIELD_REFUND_REASON,
          entitlement.getEmojiPackRefundReason().getCode());
    }
    putS(item, EmojiEntitlementDdbSchema.FIELD_IDEMPOTENCY_KEY, entitlement.getIdempotencyKey());
    putInstant(item, EmojiEntitlementDdbSchema.FIELD_CREATED_AT, entitlement.getCreatedAt());
    putInstant(item, EmojiEntitlementDdbSchema.FIELD_UPDATED_AT, entitlement.getUpdatedAt());
    item.put(
        EmojiEntitlementDdbSchema.FIELD_VER,
        AttributeValue.fromN(String.valueOf(entitlement.getVer())));
    return item;
  }

  private static Map<String, String> createExpressionAttributeNames() {
    return Map.of(
        EmojiEntitlementDdbTokens.NAME_ID,
        EmojiEntitlementDdbSchema.FIELD_ID,
        EmojiEntitlementDdbTokens.NAME_ORDER_ID,
        EmojiEntitlementDdbSchema.FIELD_ORDER_ID,
        EmojiEntitlementDdbTokens.NAME_IDEMPOTENCY_KEY,
        EmojiEntitlementDdbSchema.FIELD_IDEMPOTENCY_KEY);
  }

  private static Map<String, AttributeValue> createExpressionAttributeValues(
      EmojiEntitlement entitlement) {
    return Map.of(
        EmojiEntitlementDdbTokens.VALUE_ORDER_ID,
        AttributeValue.fromS(entitlement.getOrderId()),
        EmojiEntitlementDdbTokens.VALUE_IDEMPOTENCY_KEY,
        AttributeValue.fromS(entitlement.getIdempotencyKey()));
  }

  private static Map<String, String> refundingExpressionNames() {
    Map<String, String> names = new HashMap<>();
    names.put(EmojiEntitlementDdbTokens.NAME_STATUS, EmojiEntitlementDdbSchema.FIELD_STATUS);
    names.put(
        EmojiEntitlementDdbTokens.NAME_USER_SUB_STATUS,
        EmojiEntitlementDdbSchema.FIELD_USER_SUB_STATUS);
    names.put(
        EmojiEntitlementDdbTokens.NAME_REFUND_REQUESTED_AT,
        EmojiEntitlementDdbSchema.FIELD_REFUND_REQUESTED_AT);
    names.put(
        EmojiEntitlementDdbTokens.NAME_REFUND_REASON,
        EmojiEntitlementDdbSchema.FIELD_REFUND_REASON);
    names.put(EmojiEntitlementDdbTokens.NAME_UPDATED_AT, EmojiEntitlementDdbSchema.FIELD_UPDATED_AT);
    names.put(EmojiEntitlementDdbTokens.NAME_VER, EmojiEntitlementDdbSchema.FIELD_VER);
    return names;
  }

  private static Map<String, AttributeValue> refundExpressionValues(
      String userSub,
      String refundReason,
      String refundIdempotencyKey,
      Instant now,
      EmojiEntitlementStatus nextStatus) {
    Map<String, AttributeValue> values = new HashMap<>();
    values.put(
        EmojiEntitlementDdbTokens.VALUE_OWNED,
        AttributeValue.fromS(EmojiEntitlementStatus.OWNED.getCode()));
    values.put(
        EmojiEntitlementDdbTokens.VALUE_REFUNDING,
        AttributeValue.fromS(EmojiEntitlementStatus.REFUNDING.getCode()));
    values.put(
        EmojiEntitlementDdbTokens.VALUE_REFUNDED,
        AttributeValue.fromS(EmojiEntitlementStatus.REFUNDED.getCode()));
    values.put(EmojiEntitlementDdbTokens.VALUE_STATUS, AttributeValue.fromS(nextStatus.getCode()));
    values.put(
        EmojiEntitlementDdbTokens.VALUE_USER_STATUS,
        AttributeValue.fromS(EmojiEntitlement.userSubStatusOf(userSub, nextStatus)));
    values.put(EmojiEntitlementDdbTokens.VALUE_REASON, AttributeValue.fromS(refundReason));
    values.put(EmojiEntitlementDdbTokens.VALUE_NOW, AttributeValue.fromS(now.toString()));
    values.put(EmojiEntitlementDdbTokens.VALUE_ONE, AttributeValue.fromN("1"));
    values.put(EmojiEntitlementDdbTokens.VALUE_IDEMPOTENCY_KEY, AttributeValue.fromS(refundIdempotencyKey));
    return values;
  }

  private static void putS(Map<String, AttributeValue> item, String name, String value) {
    if (value != null && !value.isBlank()) {
      item.put(name, AttributeValue.fromS(value));
    }
  }

  private static void putInstant(Map<String, AttributeValue> item, String name, Instant value) {
    if (value != null) {
      item.put(name, AttributeValue.fromS(value.toString()));
    }
  }

  private static String requireNonBlank(String fieldName, String value) {
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException(fieldName + " must not be blank");
    }
    return value.trim();
  }
}
