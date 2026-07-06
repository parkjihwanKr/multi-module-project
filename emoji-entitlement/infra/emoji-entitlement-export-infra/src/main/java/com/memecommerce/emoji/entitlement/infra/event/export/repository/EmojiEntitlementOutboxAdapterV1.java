package com.memecommerce.emoji.entitlement.infra.event.export.repository;

import com.memecommerce.emoji.entitlement.infra.ddb.constants.EmojiEntitlementOutboxDdbExpressions;
import com.memecommerce.emoji.entitlement.infra.ddb.constants.EmojiEntitlementOutboxDdbTokens;
import com.memecommerce.emoji.entitlement.infra.ddb.outbox.EmojiEntitlementOutbox;
import com.memecommerce.emoji.entitlement.infra.ddb.schema.EmojiEntitlementOutboxDdbSchema;
import com.memecommerce.emoji.entitlement.infra.ddb.support.EmojiEntitlementOutboxRepositorySupport;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;

public class EmojiEntitlementOutboxAdapterV1 {
  private final DynamoDbClient dynamoDbClient;
  private final String table;

  public EmojiEntitlementOutboxAdapterV1(DynamoDbClient dynamoDbClient, String table) {
    this.dynamoDbClient = EmojiEntitlementOutboxRepositorySupport.requireDynamoDbClient(dynamoDbClient);
    this.table = EmojiEntitlementOutboxRepositorySupport.requireTable(table);
  }

  public void create(EmojiEntitlementOutbox outbox){
    validateOutbox(outbox);

    PutItemRequest request = PutItemRequest.builder()
        .tableName(table)
        .item(toItem(outbox))
        .conditionExpression(EmojiEntitlementOutboxDdbExpressions.CONDITION_ID_NOT_EXISTS)
        .expressionAttributeNames(
            Map.of(
                EmojiEntitlementOutboxDdbTokens.NAME_ID,
                EmojiEntitlementOutboxDdbSchema.FIELD_ID))
        .build();

    try {
      dynamoDbClient.putItem(request);
    } catch (ConditionalCheckFailedException ignored) {
      return;
    }
  }

  private void validateOutbox(EmojiEntitlementOutbox outbox){
    if (outbox == null) throw new IllegalArgumentException("outbox is required");
    requireNonBlank("id", outbox.getId());
    requireNonBlank("type", outbox.getType());
    requireNonBlank("status", outbox.getStatus());
    requireNonBlank("orderId", outbox.getOrderId());
    requireNonBlank("emojiPackId", outbox.getEmojiPackId());
    requireNonBlank("paymentId", outbox.getPaymentId());
    requireNonBlank("userSub", outbox.getUserSub());
    requireNonBlank("purchaseIdempotencyKey", outbox.getPurchaseIdempotencyKey());
    if (outbox.getCreatedAt() == null) throw new IllegalArgumentException("createdAt is required");
    if (outbox.getUpdatedAt() == null) throw new IllegalArgumentException("updatedAt is required");
  }

  private static Map<String, AttributeValue> toItem(EmojiEntitlementOutbox outbox) {
    Map<String, AttributeValue> item = new HashMap<>();
    item.put(EmojiEntitlementOutboxDdbSchema.FIELD_ID, s(outbox.getId()));
    item.put(EmojiEntitlementOutboxDdbSchema.FIELD_TYPE, s(outbox.getType()));
    item.put(EmojiEntitlementOutboxDdbSchema.FIELD_STATUS, s(outbox.getStatus()));
    item.put(EmojiEntitlementOutboxDdbSchema.FIELD_ORDER_ID, s(outbox.getOrderId()));
    item.put(EmojiEntitlementOutboxDdbSchema.FIELD_EMOJI_PACK_ID, s(outbox.getEmojiPackId()));
    item.put(EmojiEntitlementOutboxDdbSchema.FIELD_PAYMENT_ID, s(outbox.getPaymentId()));
    item.put(EmojiEntitlementOutboxDdbSchema.FIELD_USER_SUB, s(outbox.getUserSub()));
    item.put(
        EmojiEntitlementOutboxDdbSchema.FIELD_PURCHASE_IDEMPOTENCY_KEY,
        s(outbox.getPurchaseIdempotencyKey()));
    item.put(
        EmojiEntitlementOutboxDdbSchema.FIELD_PAYLOAD,
        s(outbox.getPayload() == null ? EmojiEntitlementOutboxDdbSchema.EMPTY : outbox.getPayload()));
    item.put(EmojiEntitlementOutboxDdbSchema.FIELD_CREATED_AT, n(outbox.getCreatedAt()));
    item.put(EmojiEntitlementOutboxDdbSchema.FIELD_UPDATED_AT, n(outbox.getUpdatedAt()));
    item.put(
        EmojiEntitlementOutboxDdbSchema.FIELD_LAST_ERROR,
        s(outbox.getLastError() == null ? EmojiEntitlementOutboxDdbSchema.EMPTY : outbox.getLastError()));
    return item;
  }

  private static String requireNonBlank(String fieldName, String value) {
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException(fieldName + " must not be blank");
    }
    return value;
  }

  private static AttributeValue s(String value) {
    return AttributeValue.fromS(value);
  }

  private static AttributeValue n(Instant value) {
    return AttributeValue.fromN(Long.toString(value.toEpochMilli()));
  }
}
