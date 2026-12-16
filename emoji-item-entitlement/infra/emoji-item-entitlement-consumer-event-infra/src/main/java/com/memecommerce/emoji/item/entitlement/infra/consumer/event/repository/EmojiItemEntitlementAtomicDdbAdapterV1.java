package com.memecommerce.emoji.item.entitlement.infra.consumer.event.repository;

import com.memecommerce.emoji.item.entitlement.domain.entity.EmojiItemEntitlement;
import com.memecommerce.emoji.item.entitlement.domain.entity.EmojiItemEntitlementStatus;
import com.memecommerce.emoji.item.entitlement.domain.entity.EmojiItemEntitlementType;
import com.memecommerce.emoji.item.entitlement.infra.ddb.schema.EmojiItemEntitlementDdbSchema;
import com.memecommerce.emoji.item.entitlement.infra.support.EmojiItemEntitlementRepositorySupport;
import com.memecommerce.emoji.item.entitlement.port.consumer.event.EmojiItemEntitlementConsumerMessage;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;

public class EmojiItemEntitlementAtomicDdbAdapterV1 {
  private static final String ID_PREFIX = "EMOJI_ITEM_ENTITLEMENT#";
  private final DynamoDbClient dynamoDbClient;
  private final String table;

  public EmojiItemEntitlementAtomicDdbAdapterV1(DynamoDbClient dynamoDbClient, String table) {
    this.dynamoDbClient = EmojiItemEntitlementRepositorySupport.requireDynamoDbClient(dynamoDbClient);
    this.table = EmojiItemEntitlementRepositorySupport.requireTable(table);
  }

  public void createIfAbsent(EmojiItemEntitlementConsumerMessage message, Instant now) {
    EmojiItemEntitlementType type = EmojiItemEntitlementType.fromCode(message.itemType());
    if (type == null) throw new IllegalArgumentException("itemType is required");
    try {
      dynamoDbClient.putItem(PutItemRequest.builder()
          .tableName(table)
          .item(createItem(message, type, now))
          .conditionExpression("attribute_not_exists(#id)")
          .expressionAttributeNames(Map.of("#id", EmojiItemEntitlementDdbSchema.FIELD_ID))
          .build());
    } catch (ConditionalCheckFailedException ignored) {
      // 동일 orderId 재수신은 이미 처리된 것으로 간주한다.
    }
  }

  public void markRefundingIfOwned(EmojiItemEntitlementConsumerMessage message, Instant now) {
    transition(message, now, EmojiItemEntitlementStatus.OWNED,
        EmojiItemEntitlementStatus.REFUNDING, true);
  }

  public void markRefundedIfRefunding(EmojiItemEntitlementConsumerMessage message, Instant now) {
    transition(message, now, EmojiItemEntitlementStatus.REFUNDING,
        EmojiItemEntitlementStatus.REFUNDED, false);
  }

  private void transition(EmojiItemEntitlementConsumerMessage message, Instant now,
      EmojiItemEntitlementStatus expected, EmojiItemEntitlementStatus next,
      boolean setRefundRequestedAt) {
    String updateExpression = "SET #status = :next, #userSubStatus = :userSubStatus, "
        + "#userSubStatusType = :userSubStatusType, #refundIdempotencyKey = :refundIdempotencyKey, "
        + "#updatedAt = :now";
    if (setRefundRequestedAt) updateExpression += ", #refundRequestedAt = :now";
    else updateExpression += ", #refundedAt = :now";
    updateExpression += " ADD #ver :one";

    try {
      dynamoDbClient.updateItem(UpdateItemRequest.builder()
          .tableName(table)
          .key(Map.of(EmojiItemEntitlementDdbSchema.FIELD_ID, s(idOf(message.orderId()))))
          .updateExpression(updateExpression)
          .conditionExpression("attribute_exists(#id) AND #status = :expected")
          .expressionAttributeNames(names(setRefundRequestedAt))
          .expressionAttributeValues(transitionValues(message, now, expected, next))
          .build());
    } catch (ConditionalCheckFailedException ignored) {
      if (!isAlreadyApplied(message.orderId(), next)) {
        throw new IllegalStateException(
            "entitlement transition is not ready. orderId=" + message.orderId()
                + ", expected=" + expected.getCode());
      }
    }
  }

  private static Map<String, AttributeValue> createItem(
      EmojiItemEntitlementConsumerMessage message, EmojiItemEntitlementType type, Instant now) {
    Map<String, AttributeValue> item = new HashMap<>();
    put(item, EmojiItemEntitlementDdbSchema.FIELD_ID, idOf(message.orderId()));
    put(item, EmojiItemEntitlementDdbSchema.FIELD_USER_SUB, message.userSub());
    put(item, EmojiItemEntitlementDdbSchema.FIELD_ITEM_TYPE, type.getCode());
    put(item, EmojiItemEntitlementDdbSchema.FIELD_ITEM_ID, message.itemId());
    put(item, EmojiItemEntitlementDdbSchema.FIELD_ENTITLEMENT_ID, idOf(message.orderId()));
    put(item, EmojiItemEntitlementDdbSchema.FIELD_ORDER_ID, message.orderId());
    put(item, EmojiItemEntitlementDdbSchema.FIELD_PAYMENT_ID, message.paymentId());
    putBoolean(item, EmojiItemEntitlementDdbSchema.FIELD_IS_DERIVATIVE, message.isDerivative());
    put(item, EmojiItemEntitlementDdbSchema.FIELD_STATUS, EmojiItemEntitlementStatus.OWNED.getCode());
    put(item, EmojiItemEntitlementDdbSchema.FIELD_USER_SUB_STATUS,
        EmojiItemEntitlement.userSubStatusOf(message.userSub(), EmojiItemEntitlementStatus.OWNED));
    put(item, EmojiItemEntitlementDdbSchema.FIELD_USER_SUB_STATUS_TYPE,
        EmojiItemEntitlement.userSubStatusTypeOf(message.userSub(), EmojiItemEntitlementStatus.OWNED, type));
    putNumber(item, EmojiItemEntitlementDdbSchema.FIELD_PURCHASED_AT, now.toEpochMilli());
    put(item, EmojiItemEntitlementDdbSchema.FIELD_PURCHASE_IDEMPOTENCY_KEY, message.idempotencyKey());
    putNumber(item, EmojiItemEntitlementDdbSchema.FIELD_CREATED_AT, now.toEpochMilli());
    putNumber(item, EmojiItemEntitlementDdbSchema.FIELD_UPDATED_AT, now.toEpochMilli());
    item.put(EmojiItemEntitlementDdbSchema.FIELD_VER, AttributeValue.fromN("0"));
    return item;
  }

  private static Map<String, String> names(boolean refunding) {
    Map<String, String> names = new HashMap<>();
    names.put("#id", EmojiItemEntitlementDdbSchema.FIELD_ID);
    names.put("#status", EmojiItemEntitlementDdbSchema.FIELD_STATUS);
    names.put("#userSubStatus", EmojiItemEntitlementDdbSchema.FIELD_USER_SUB_STATUS);
    names.put("#userSubStatusType", EmojiItemEntitlementDdbSchema.FIELD_USER_SUB_STATUS_TYPE);
    names.put("#refundIdempotencyKey", EmojiItemEntitlementDdbSchema.FIELD_REFUND_IDEMPOTENCY_KEY);
    names.put("#updatedAt", EmojiItemEntitlementDdbSchema.FIELD_UPDATED_AT);
    names.put("#ver", EmojiItemEntitlementDdbSchema.FIELD_VER);
    names.put(refunding ? "#refundRequestedAt" : "#refundedAt",
        refunding ? EmojiItemEntitlementDdbSchema.FIELD_REFUND_REQUESTED_AT
            : EmojiItemEntitlementDdbSchema.FIELD_REFUNDED_AT);
    return names;
  }

  private static Map<String, AttributeValue> transitionValues(
      EmojiItemEntitlementConsumerMessage message, Instant now,
      EmojiItemEntitlementStatus expected, EmojiItemEntitlementStatus next) {
    EmojiItemEntitlementType type = EmojiItemEntitlementType.fromCode(message.itemType());
    return Map.of(
        ":expected", s(expected.getCode()), ":next", s(next.getCode()),
        ":userSubStatus", s(EmojiItemEntitlement.userSubStatusOf(message.userSub(), next)),
        ":userSubStatusType", s(EmojiItemEntitlement.userSubStatusTypeOf(message.userSub(), next, type)),
        ":refundIdempotencyKey", s(message.idempotencyKey()),
        ":now", AttributeValue.fromN(Long.toString(now.toEpochMilli())),
        ":one", AttributeValue.fromN("1"));
  }

  private boolean isAlreadyApplied(String orderId, EmojiItemEntitlementStatus next) {
    Map<String, AttributeValue> item = dynamoDbClient.getItem(GetItemRequest.builder()
        .tableName(table)
        .key(Map.of(EmojiItemEntitlementDdbSchema.FIELD_ID, s(idOf(orderId))))
        .consistentRead(true)
        .projectionExpression("#status")
        .expressionAttributeNames(Map.of("#status", EmojiItemEntitlementDdbSchema.FIELD_STATUS))
        .build()).item();
    AttributeValue status = item == null ? null : item.get(EmojiItemEntitlementDdbSchema.FIELD_STATUS);
    if (status == null || status.s() == null) return false;
    return next == EmojiItemEntitlementStatus.REFUNDING
        ? EmojiItemEntitlementStatus.REFUNDING.getCode().equals(status.s())
            || EmojiItemEntitlementStatus.REFUNDED.getCode().equals(status.s())
        : EmojiItemEntitlementStatus.REFUNDED.getCode().equals(status.s());
  }

  private static String idOf(String orderId) { return ID_PREFIX + orderId; }
  private static void put(Map<String, AttributeValue> item, String name, String value) { item.put(name, s(value)); }
  private static void putNumber(Map<String, AttributeValue> item, String name, long value) {
    item.put(name, AttributeValue.fromN(Long.toString(value)));
  }
  private static void putBoolean(Map<String, AttributeValue> item, String name, Boolean value) {
    if (value != null) item.put(name, AttributeValue.fromBool(value));
  }
  private static AttributeValue s(String value) { return AttributeValue.fromS(value); }
}
