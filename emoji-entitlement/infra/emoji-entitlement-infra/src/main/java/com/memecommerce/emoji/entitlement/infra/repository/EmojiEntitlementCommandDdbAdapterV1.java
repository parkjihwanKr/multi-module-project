package com.memecommerce.emoji.entitlement.infra.repository;

import com.memecommerce.emoji.entitlement.domain.entity.EmojiEntitlement;
import com.memecommerce.emoji.entitlement.domain.entity.EmojiEntitlementStatus;
import com.memecommerce.emoji.entitlement.domain.entity.EmojiPackRefundReason;
import com.memecommerce.emoji.entitlement.infra.ddb.constants.EmojiEntitlementDdbExpressions;
import com.memecommerce.emoji.entitlement.infra.ddb.constants.EmojiEntitlementDdbTokens;
import com.memecommerce.emoji.entitlement.infra.ddb.schema.EmojiEntitlementDdbSchema;
import com.memecommerce.emoji.entitlement.infra.support.EmojiEntitlementRepositorySupport;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ReturnValue;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemResponse;

public class EmojiEntitlementCommandDdbAdapterV1 {

  private final DynamoDbClient dynamoDbClient;
  private final String table;

  public EmojiEntitlementCommandDdbAdapterV1(DynamoDbClient dynamoDbClient, String table) {
    this.dynamoDbClient = EmojiEntitlementRepositorySupport.requireDynamoDbClient(dynamoDbClient);
    this.table = EmojiEntitlementRepositorySupport.requireTable(table);
  }

  public void save(EmojiEntitlement entitlement, Instant now) {
    validate(entitlement);

    PutItemRequest request = PutItemRequest.builder()
        .tableName(table)
        .item(toItem(entitlement))
        .conditionExpression(EmojiEntitlementDdbExpressions.conditionCreateIdempotent())
        .expressionAttributeNames(expressionAttributeNames())
        .expressionAttributeValues(expressionAttributeValues(entitlement))
        .build();

    dynamoDbClient.putItem(request);
  }

  public EmojiEntitlement markRefunding(
      String orderId, String userSub, String refundReason, Instant now) {
    return updateRefundStatus(
        orderId,
        userSub,
        refundReason,
        now,
        EmojiEntitlementStatus.REFUNDING,
        EmojiEntitlementDdbExpressions.updateMarkRefunding(),
        EmojiEntitlementDdbExpressions.conditionCanMarkRefunding(),
        refundingExpressionNames());
  }

  public EmojiEntitlement markRefunded(
      String orderId, String userSub, String refundReason, Instant now) {
    return updateRefundStatus(
        orderId,
        userSub,
        refundReason,
        now,
        EmojiEntitlementStatus.REFUNDED,
        EmojiEntitlementDdbExpressions.updateMarkRefunded(),
        EmojiEntitlementDdbExpressions.conditionCanMarkRefunded(),
        refundedExpressionNames());
  }

  private EmojiEntitlement updateRefundStatus(
      String orderId,
      String userSub,
      String refundReason,
      Instant now,
      EmojiEntitlementStatus nextStatus,
      String updateExpression,
      String conditionExpression,
      Map<String, String> expressionNames) {
    UpdateItemResponse response =
        dynamoDbClient.updateItem(
            u ->
                u.tableName(table)
                    .key(EmojiEntitlementRepositorySupport.pk(EmojiEntitlement.idOf(orderId)))
                    .updateExpression(updateExpression)
                    .conditionExpression(conditionExpression)
                    .expressionAttributeNames(expressionNames)
                    .expressionAttributeValues(
                        refundExpressionValues(userSub, refundReason, now, nextStatus))
                    .returnValues(ReturnValue.ALL_NEW));

    return toDomain(response.attributes());
  }

  private static void validate(EmojiEntitlement entitlement) {
    if (entitlement == null) {
      throw new IllegalArgumentException("entitlement must not be null");
    }
    if (entitlement.getStatus() == null) {
      throw new IllegalArgumentException("status must not be null");
    }
    if (entitlement.getIdempotencyKey() == null || entitlement.getIdempotencyKey().isBlank()) {
      throw new IllegalArgumentException("idempotencyKey must not be blank");
    }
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

  private static Map<String, String> expressionAttributeNames() {
    return Map.of(
        EmojiEntitlementDdbTokens.NAME_ID,
        EmojiEntitlementDdbSchema.FIELD_ID,
        EmojiEntitlementDdbTokens.NAME_ORDER_ID,
        EmojiEntitlementDdbSchema.FIELD_ORDER_ID,
        EmojiEntitlementDdbTokens.NAME_IDEMPOTENCY_KEY,
        EmojiEntitlementDdbSchema.FIELD_IDEMPOTENCY_KEY);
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
    names.put(EmojiEntitlementDdbTokens.NAME_REFUND_REASON, EmojiEntitlementDdbSchema.FIELD_REFUND_REASON);
    names.put(EmojiEntitlementDdbTokens.NAME_UPDATED_AT, EmojiEntitlementDdbSchema.FIELD_UPDATED_AT);
    names.put(EmojiEntitlementDdbTokens.NAME_VER, EmojiEntitlementDdbSchema.FIELD_VER);
    return names;
  }

  private static Map<String, String> refundedExpressionNames() {
    Map<String, String> names = new HashMap<>();
    names.put(EmojiEntitlementDdbTokens.NAME_STATUS, EmojiEntitlementDdbSchema.FIELD_STATUS);
    names.put(
        EmojiEntitlementDdbTokens.NAME_USER_SUB_STATUS,
        EmojiEntitlementDdbSchema.FIELD_USER_SUB_STATUS);
    names.put(
        EmojiEntitlementDdbTokens.NAME_REFUNDED_AT,
        EmojiEntitlementDdbSchema.FIELD_REFUNDED_AT);
    names.put(EmojiEntitlementDdbTokens.NAME_REFUND_REASON, EmojiEntitlementDdbSchema.FIELD_REFUND_REASON);
    names.put(EmojiEntitlementDdbTokens.NAME_UPDATED_AT, EmojiEntitlementDdbSchema.FIELD_UPDATED_AT);
    names.put(EmojiEntitlementDdbTokens.NAME_VER, EmojiEntitlementDdbSchema.FIELD_VER);
    return names;
  }

  private static Map<String, AttributeValue> refundExpressionValues(
      String userSub, String refundReason, Instant now, EmojiEntitlementStatus nextStatus) {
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
    return values;
  }

  private static Map<String, AttributeValue> expressionAttributeValues(
      EmojiEntitlement entitlement) {
    return Map.of(
        EmojiEntitlementDdbTokens.VALUE_ORDER_ID,
        AttributeValue.fromS(entitlement.getOrderId()),
        EmojiEntitlementDdbTokens.VALUE_IDEMPOTENCY_KEY,
        AttributeValue.fromS(entitlement.getIdempotencyKey()));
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

  private static EmojiEntitlement toDomain(Map<String, AttributeValue> item) {
    return EmojiEntitlement.builder()
        .id(readS(item, EmojiEntitlementDdbSchema.FIELD_ID))
        .userSub(readS(item, EmojiEntitlementDdbSchema.FIELD_USER_SUB))
        .emojiPackId(readS(item, EmojiEntitlementDdbSchema.FIELD_EMOJI_PACK_ID))
        .orderId(readS(item, EmojiEntitlementDdbSchema.FIELD_ORDER_ID))
        .paymentId(readS(item, EmojiEntitlementDdbSchema.FIELD_PAYMENT_ID))
        .status(EmojiEntitlementStatus.fromCode(readS(item, EmojiEntitlementDdbSchema.FIELD_STATUS)))
        .purchasedAt(readInstant(item, EmojiEntitlementDdbSchema.FIELD_PURCHASED_AT))
        .refundRequestedAt(readInstant(item, EmojiEntitlementDdbSchema.FIELD_REFUND_REQUESTED_AT))
        .refundedAt(readInstant(item, EmojiEntitlementDdbSchema.FIELD_REFUNDED_AT))
        .emojiPackRefundReason(
            EmojiPackRefundReason.fromCode(readS(item, EmojiEntitlementDdbSchema.FIELD_REFUND_REASON)))
        .idempotencyKey(readS(item, EmojiEntitlementDdbSchema.FIELD_IDEMPOTENCY_KEY))
        .createdAt(readInstant(item, EmojiEntitlementDdbSchema.FIELD_CREATED_AT))
        .updatedAt(readInstant(item, EmojiEntitlementDdbSchema.FIELD_UPDATED_AT))
        .ver(readLong(item, EmojiEntitlementDdbSchema.FIELD_VER))
        .build();
  }

  private static String readS(Map<String, AttributeValue> item, String fieldName) {
    AttributeValue value = item.get(fieldName);
    return value == null ? null : value.s();
  }

  private static Instant readInstant(Map<String, AttributeValue> item, String fieldName) {
    String value = readS(item, fieldName);
    return value == null || value.isBlank() ? null : Instant.parse(value);
  }

  private static Long readLong(Map<String, AttributeValue> item, String fieldName) {
    AttributeValue value = item.get(fieldName);
    return value == null || value.n() == null || value.n().isBlank()
        ? null
        : Long.parseLong(value.n());
  }
}
