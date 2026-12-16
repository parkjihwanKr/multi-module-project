package com.memecommerce.emoji.infra.mapper;

import com.memecommerce.commerce.catalog.outbox.contract.CommerceCatalogEventType;
import com.memecommerce.commerce.catalog.outbox.contract.CommerceCatalogOutboxFields;
import com.memecommerce.commerce.catalog.outbox.contract.CommerceCatalogOutboxStatusValue;
import com.memecommerce.commerce.catalog.outbox.contract.CommerceCatalogSourceType;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.Put;

public final class EmojiCatalogOutboxPutMapper {

  private static final String NAME_ID = "#id";
  private static final String CONDITION_NOT_EXISTS_ID = "attribute_not_exists(#id)";
  private static final long INITIAL_RETRY_COUNT = 0L;

  private EmojiCatalogOutboxPutMapper() {
  }

  public static Put buildPatchEmojiOutboxPut(
      String tableName,
      String outboxId,
      String emojiId,
      String payload,
      Instant now
  ) {
    return buildEmojiOutboxPut(
        tableName,
        outboxId,
        emojiId,
        payload,
        CommerceCatalogEventType.UPDATED,
        now);
  }

  public static Put buildCreateEmojiOutboxPut(
      String tableName, String outboxId, String emojiId, String payload, Instant now) {
    return buildEmojiOutboxPut(
        tableName, outboxId, emojiId, payload, CommerceCatalogEventType.CREATED, now);
  }

  public static Put buildApproveEmojiOutboxPut(
      String tableName,
      String outboxId,
      String emojiId,
      String payload,
      Instant now
  ) {
    return buildEmojiOutboxPut(
        tableName,
        outboxId,
        emojiId,
        payload,
        CommerceCatalogEventType.APPROVED,
        now);
  }

  public static Put buildRejectEmojiOutboxPut(
      String tableName, String outboxId, String emojiId, String payload, Instant now) {
    return buildEmojiOutboxPut(
        tableName, outboxId, emojiId, payload, CommerceCatalogEventType.REJECTED, now);
  }

  public static Put buildSoftDeleteEmojiOutboxPut(
      String tableName, String outboxId, String emojiId, String payload, Instant now) {
    return buildEmojiOutboxPut(
        tableName, outboxId, emojiId, payload, CommerceCatalogEventType.DELETED, now);
  }

  public static Put buildRestoreEmojiOutboxPut(
      String tableName, String outboxId, String emojiId, String payload, Instant now) {
    return buildEmojiOutboxPut(
        tableName, outboxId, emojiId, payload, CommerceCatalogEventType.RESTORED, now);
  }

  private static Put buildEmojiOutboxPut(
      String tableName,
      String outboxId,
      String emojiId,
      String payload,
      CommerceCatalogEventType eventType,
      Instant now
  ) {
    requireText("tableName", tableName);
    requireText("outboxId", outboxId);
    requireText("emojiId", emojiId);
    requireText("payload", payload);
    Objects.requireNonNull(eventType, "eventType must not be null");
    Objects.requireNonNull(now, "now must not be null");

    String occurredAt = now.toString();
    Map<String, AttributeValue> item = new HashMap<>();

    item.put(CommerceCatalogOutboxFields.FIELD_ID, stringValue(outboxId));
    item.put(
        CommerceCatalogOutboxFields.FIELD_SOURCE_TYPE,
        stringValue(CommerceCatalogSourceType.EMOJI.name()));
    item.put(CommerceCatalogOutboxFields.FIELD_SOURCE_ID, stringValue(emojiId));
    item.put(
        CommerceCatalogOutboxFields.FIELD_EVENT_TYPE,
        stringValue(eventType.name()));
    item.put(CommerceCatalogOutboxFields.FIELD_PAYLOAD, stringValue(payload));
    item.put(
        CommerceCatalogOutboxFields.FIELD_STATUS,
        stringValue(CommerceCatalogOutboxStatusValue.PENDING));
    item.put(
        CommerceCatalogOutboxFields.FIELD_RETRY_COUNT,
        numberValue(INITIAL_RETRY_COUNT));
    item.put(CommerceCatalogOutboxFields.FIELD_CREATED_AT, stringValue(occurredAt));
    item.put(CommerceCatalogOutboxFields.FIELD_UPDATED_AT, stringValue(occurredAt));
    item.put(CommerceCatalogOutboxFields.FIELD_AVAILABLE_AT, stringValue(occurredAt));

    return Put.builder()
        .tableName(tableName)
        .item(item)
        .conditionExpression(CONDITION_NOT_EXISTS_ID)
        .expressionAttributeNames(Map.of(NAME_ID, CommerceCatalogOutboxFields.FIELD_ID))
        .build();
  }

  private static AttributeValue stringValue(String value) {
    return AttributeValue.fromS(value);
  }

  private static AttributeValue numberValue(long value) {
    return AttributeValue.fromN(Long.toString(value));
  }

  private static void requireText(String fieldName, String value) {
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException(fieldName + " must not be blank");
    }
  }
}
