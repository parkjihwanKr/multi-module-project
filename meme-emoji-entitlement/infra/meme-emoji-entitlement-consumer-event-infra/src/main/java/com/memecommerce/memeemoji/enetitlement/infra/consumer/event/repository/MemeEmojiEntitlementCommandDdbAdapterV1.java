package com.memecommerce.memeemoji.enetitlement.infra.consumer.event.repository;

import com.memecommerce.memeemoji.enetitlement.infra.ddb.constants.MemeEmojiEntitlementDdbExpressions;
import com.memecommerce.memeemoji.enetitlement.infra.ddb.constants.MemeEmojiEntitlementDdbTokens;
import com.memecommerce.memeemoji.enetitlement.infra.consumer.event.validator.MemeEmojiEntitlementConsumerEventValidator;
import com.memecommerce.memeemoji.enetitlement.infra.ddb.schema.MemeEmojiEntitlementDdbSchema;
import com.memecommerce.memeemoji.enetitlement.infra.ddb.support.MemeEmojiEntitlementRepositorySupport;
import com.memecommerce.memeemoji.entitlement.domain.entity.MemeEmojiEntitlement;
import com.memecommerce.memeemoji.entitlement.domain.entity.MemeEmojiEntitlementStatus;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;

public class MemeEmojiEntitlementCommandDdbAdapterV1 {
  private final DynamoDbClient dynamoDbClient;
  private final String table;
  private final MemeEmojiEntitlementConsumerEventValidator validator;

  public MemeEmojiEntitlementCommandDdbAdapterV1(
      DynamoDbClient dynamoDbClient, String table, MemeEmojiEntitlementConsumerEventValidator validator) {
    this.dynamoDbClient =
        MemeEmojiEntitlementRepositorySupport.requireDynamoDbClient(dynamoDbClient);
    this.table = MemeEmojiEntitlementRepositorySupport.requireTable(table);
    this.validator = validator;
  }

  public void save(MemeEmojiEntitlement entitlement){
    validator.save(entitlement);

    PutItemRequest request = PutItemRequest.builder()
        .tableName(table)
        .item(toItem(entitlement))
        .conditionExpression(MemeEmojiEntitlementDdbExpressions.conditionCreateIdempotent())
        .expressionAttributeNames(expressionAttributeNames())
        .expressionAttributeValues(expressionAttributeValues(entitlement))
        .build();

    dynamoDbClient.putItem(request);
  }

  public void markRefunding(
      String orderId,
      String userSub,
      String reason,
      String refundIdempotencyKey,
      Instant now) {
    dynamoDbClient.updateItem(
        UpdateItemRequest.builder()
            .tableName(table)
            .key(Map.of(
                MemeEmojiEntitlementDdbSchema.FIELD_ID,
                AttributeValue.fromS(MemeEmojiEntitlement.idOf(orderId))))
            .updateExpression("SET #status = :refunding, #refundRequestedAt = :now, "
                + "#refundReason = :reason, #refundIdempotencyKey = :refundIdempotencyKey, "
                + "#updatedAt = :now")
            .conditionExpression("#userSub = :userSub AND #status = :owned")
            .expressionAttributeNames(Map.of(
                "#status", MemeEmojiEntitlementDdbSchema.FIELD_STATUS,
                "#userSub", MemeEmojiEntitlementDdbSchema.FIELD_USER_SUB,
                "#refundRequestedAt", MemeEmojiEntitlementDdbSchema.FIELD_REFUND_REQUESTED_AT,
                "#refundReason", MemeEmojiEntitlementDdbSchema.FIELD_REFUND_REASON,
                "#refundIdempotencyKey", MemeEmojiEntitlementDdbSchema.FIELD_REFUND_IDEMPOTENCY_KEY,
                "#updatedAt", MemeEmojiEntitlementDdbSchema.FIELD_UPDATED_AT))
            .expressionAttributeValues(Map.of(
                ":refunding", AttributeValue.fromS(MemeEmojiEntitlementStatus.REFUNDING.getCode()),
                ":owned", AttributeValue.fromS(MemeEmojiEntitlementStatus.OWNED.getCode()),
                ":userSub", AttributeValue.fromS(userSub),
                ":reason", AttributeValue.fromS(reason),
                ":refundIdempotencyKey", AttributeValue.fromS(refundIdempotencyKey),
                ":now", AttributeValue.fromS(now.toString())))
            .build());
  }

  private static Map<String, AttributeValue> toItem(MemeEmojiEntitlement entitlement) {
    Map<String, AttributeValue> item = new HashMap<>();
    putS(item, MemeEmojiEntitlementDdbSchema.FIELD_ID, entitlement.getId());
    putS(item, MemeEmojiEntitlementDdbSchema.FIELD_USER_SUB, entitlement.getUserSub());
    putS(
        item,
        MemeEmojiEntitlementDdbSchema.FIELD_USER_SUB_STATUS,
        MemeEmojiEntitlement.userSubStatusOf(entitlement.getUserSub(), entitlement.getStatus()));
    putS(
        item,
        MemeEmojiEntitlementDdbSchema.FIELD_MEME_EMOJI_PACK_ID,
        entitlement.getMemeEmojiPackId());
    putS(item, MemeEmojiEntitlementDdbSchema.FIELD_ORDER_ID, entitlement.getOrderId());
    putS(item, MemeEmojiEntitlementDdbSchema.FIELD_PAYMENT_ID, entitlement.getPaymentId());
    putS(item, MemeEmojiEntitlementDdbSchema.FIELD_STATUS, entitlement.getStatus().getCode());
    putInstant(item, MemeEmojiEntitlementDdbSchema.FIELD_PURCHASED_AT, entitlement.getPurchasedAt());
    putInstant(
        item,
        MemeEmojiEntitlementDdbSchema.FIELD_REFUND_REQUESTED_AT,
        entitlement.getRefundRequestedAt());
    putInstant(item, MemeEmojiEntitlementDdbSchema.FIELD_REFUNDED_AT, entitlement.getRefundedAt());
    if (entitlement.getMemeEmojiPackRefundReason() != null) {
      putS(
          item,
          MemeEmojiEntitlementDdbSchema.FIELD_REFUND_REASON,
          entitlement.getMemeEmojiPackRefundReason().getCode());
    }
    putS(
        item,
        MemeEmojiEntitlementDdbSchema.FIELD_PURCHASE_IDEMPOTENCY_KEY,
        entitlement.getPurchaseIdempotencyKey());
    putS(
        item,
        MemeEmojiEntitlementDdbSchema.FIELD_REFUND_IDEMPOTENCY_KEY,
        entitlement.getRefundIdempotencyKey());
    putInstant(item, MemeEmojiEntitlementDdbSchema.FIELD_CREATED_AT, entitlement.getCreatedAt());
    putInstant(item, MemeEmojiEntitlementDdbSchema.FIELD_UPDATED_AT, entitlement.getUpdatedAt());
    item.put(
        MemeEmojiEntitlementDdbSchema.FIELD_VER,
        AttributeValue.fromN(String.valueOf(entitlement.getVer())));
    return item;
  }

  private static Map<String, String> expressionAttributeNames() {
    return Map.of(
        MemeEmojiEntitlementDdbTokens.NAME_ID,
        MemeEmojiEntitlementDdbSchema.FIELD_ID,
        MemeEmojiEntitlementDdbTokens.NAME_ORDER_ID,
        MemeEmojiEntitlementDdbSchema.FIELD_ORDER_ID,
        MemeEmojiEntitlementDdbTokens.NAME_PURCHASE_IDEMPOTENCY_KEY,
        MemeEmojiEntitlementDdbSchema.FIELD_PURCHASE_IDEMPOTENCY_KEY);
  }

  private static Map<String, AttributeValue> expressionAttributeValues(
      MemeEmojiEntitlement entitlement) {
    return Map.of(
        MemeEmojiEntitlementDdbTokens.VALUE_ORDER_ID,
        AttributeValue.fromS(entitlement.getOrderId()),
        MemeEmojiEntitlementDdbTokens.VALUE_PURCHASE_IDEMPOTENCY_KEY,
        AttributeValue.fromS(entitlement.getPurchaseIdempotencyKey()));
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
}
