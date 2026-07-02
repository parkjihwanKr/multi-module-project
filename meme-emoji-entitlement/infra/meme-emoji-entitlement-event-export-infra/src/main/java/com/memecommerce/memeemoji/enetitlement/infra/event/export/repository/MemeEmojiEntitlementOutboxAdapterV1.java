package com.memecommerce.memeemoji.enetitlement.infra.event.export.repository;

import com.memecommerce.memeemoji.enetitlement.infra.ddb.constants.MemeEmojiEntitlementOutboxDdbExpressions;
import com.memecommerce.memeemoji.enetitlement.infra.ddb.constants.MemeEmojiEntitlementOutboxDdbTokens;
import com.memecommerce.memeemoji.enetitlement.infra.ddb.outbox.MemeEmojiEntitlementOutbox;
import com.memecommerce.memeemoji.enetitlement.infra.ddb.schema.MemeEmojiEntitlementOutboxDdbSchema;
import com.memecommerce.memeemoji.enetitlement.infra.ddb.support.MemeEmojiEntitlementRepositorySupport;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;

public class MemeEmojiEntitlementOutboxAdapterV1 {
  private final DynamoDbClient dynamoDbClient;
  private final String table;

  public MemeEmojiEntitlementOutboxAdapterV1(
      DynamoDbClient dynamoDbClient, String table) {
    this.dynamoDbClient = MemeEmojiEntitlementRepositorySupport.requireDynamoDbClient(dynamoDbClient);
    this.table = MemeEmojiEntitlementRepositorySupport.requireTable(table);
  }

  public void create(MemeEmojiEntitlementOutbox outbox){
    validateOutbox(outbox);

    PutItemRequest request = PutItemRequest.builder()
        .tableName(table)
        .item(toItem(outbox))
        .conditionExpression(MemeEmojiEntitlementOutboxDdbExpressions.CONDITION_ID_NOT_EXISTS)
        .expressionAttributeNames(
            Map.of(
                MemeEmojiEntitlementOutboxDdbTokens.NAME_ID,
                MemeEmojiEntitlementOutboxDdbSchema.FIELD_ID))
        .build();

    try {
      dynamoDbClient.putItem(request);
    } catch (ConditionalCheckFailedException ignored) {
      return;
    }
  }

  private void validateOutbox(MemeEmojiEntitlementOutbox outbox){
    if (outbox == null) throw new IllegalArgumentException("outbox is required");
    requireNonBlank("id", outbox.getId());
    requireNonBlank("type", outbox.getType());
    requireNonBlank("status", outbox.getStatus());
    requireNonBlank("orderId", outbox.getOrderId());
    requireNonBlank("memeEmojiPackId", outbox.getMemeEmojiPackId());
    requireNonBlank("paymentId", outbox.getPaymentId());
    requireNonBlank("userSub", outbox.getUserSub());
    requireNonBlank("purchaseIdempotencyKey", outbox.getPurchaseIdempotencyKey());
    if (outbox.getCreatedAt() == null) throw new IllegalArgumentException("createdAt is required");
    if (outbox.getUpdatedAt() == null) throw new IllegalArgumentException("updatedAt is required");
  }

  private static Map<String, AttributeValue> toItem(MemeEmojiEntitlementOutbox outbox) {
    Map<String, AttributeValue> item = new HashMap<>();
    item.put(MemeEmojiEntitlementOutboxDdbSchema.FIELD_ID, s(outbox.getId()));
    item.put(MemeEmojiEntitlementOutboxDdbSchema.FIELD_TYPE, s(outbox.getType()));
    item.put(MemeEmojiEntitlementOutboxDdbSchema.FIELD_STATUS, s(outbox.getStatus()));
    item.put(MemeEmojiEntitlementOutboxDdbSchema.FIELD_ORDER_ID, s(outbox.getOrderId()));
    item.put(MemeEmojiEntitlementOutboxDdbSchema.FIELD_MEME_EMOJI_PACK_ID, s(outbox.getMemeEmojiPackId()));
    item.put(MemeEmojiEntitlementOutboxDdbSchema.FIELD_PAYMENT_ID, s(outbox.getPaymentId()));
    item.put(MemeEmojiEntitlementOutboxDdbSchema.FIELD_USER_SUB, s(outbox.getUserSub()));
    item.put(
        MemeEmojiEntitlementOutboxDdbSchema.FIELD_PURCHASE_IDEMPOTENCY_KEY,
        s(outbox.getPurchaseIdempotencyKey()));
    item.put(
        MemeEmojiEntitlementOutboxDdbSchema.FIELD_PAYLOAD,
        s(outbox.getPayload() == null ? MemeEmojiEntitlementOutboxDdbSchema.EMPTY : outbox.getPayload()));
    item.put(MemeEmojiEntitlementOutboxDdbSchema.FIELD_CREATED_AT, n(outbox.getCreatedAt()));
    item.put(MemeEmojiEntitlementOutboxDdbSchema.FIELD_UPDATED_AT, n(outbox.getUpdatedAt()));
    item.put(
        MemeEmojiEntitlementOutboxDdbSchema.FIELD_LAST_ERROR,
        s(outbox.getLastError() == null ? MemeEmojiEntitlementOutboxDdbSchema.EMPTY : outbox.getLastError()));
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
