package com.memecommerce.memeemoji.infra.mapper;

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

public final class MemeEmojiCatalogOutboxPutMapper {

  private static final String NAME_ID = "#id";
  private static final String CONDITION_NOT_EXISTS_ID = "attribute_not_exists(#id)";
  private static final long INITIAL_RETRY_COUNT = 0L;

  private MemeEmojiCatalogOutboxPutMapper() {
  }

  public static Put buildCreateMemeEmojiOutboxPut(
      String tableName,
      String outboxId,
      String memeEmojiId,
      String payload,
      Instant now
  ) {
    return buildMemeEmojiOutboxPut(
        tableName,
        outboxId,
        memeEmojiId,
        payload,
        CommerceCatalogEventType.CREATED,
        now);
  }

  public static Put buildPatchMemeEmojiOutboxPut(
      String tableName,
      String outboxId,
      String memeEmojiId,
      String payload,
      Instant now
  ) {
    return buildMemeEmojiOutboxPut(
        tableName,
        outboxId,
        memeEmojiId,
        payload,
        CommerceCatalogEventType.UPDATED,
        now);
  }

  public static Put buildApproveMemeEmojiOutboxPut(
      String tableName,
      String outboxId,
      String memeEmojiId,
      String payload,
      Instant now
  ) {
    return buildMemeEmojiOutboxPut(
        tableName,
        outboxId,
        memeEmojiId,
        payload,
        CommerceCatalogEventType.APPROVED,
        now);
  }

  public static Put buildDraftApprovedMemeEmojiOutboxPut(
      String tableName, String outboxId, String memeEmojiId, String payload, Instant now) {
    return buildMemeEmojiOutboxPut(
        tableName, outboxId, memeEmojiId, payload, CommerceCatalogEventType.DRAFT_APPROVED, now);
  }

  public static Put buildDraftRejectedMemeEmojiOutboxPut(
      String tableName, String outboxId, String memeEmojiId, String payload, Instant now) {
    return buildMemeEmojiOutboxPut(
        tableName, outboxId, memeEmojiId, payload, CommerceCatalogEventType.DRAFT_REJECTED, now);
  }

  public static Put buildFinalsApprovedMemeEmojiOutboxPut(
      String tableName, String outboxId, String memeEmojiId, String payload, Instant now) {
    return buildMemeEmojiOutboxPut(
        tableName, outboxId, memeEmojiId, payload, CommerceCatalogEventType.FINALS_APPROVED, now);
  }

  public static Put buildFinalsRejectedMemeEmojiOutboxPut(
      String tableName, String outboxId, String memeEmojiId, String payload, Instant now) {
    return buildMemeEmojiOutboxPut(
        tableName, outboxId, memeEmojiId, payload, CommerceCatalogEventType.FINALS_REJECTED, now);
  }

  public static Put buildPaymentConfirmedMemeEmojiOutboxPut(
      String tableName, String outboxId, String memeEmojiId, String payload, Instant now) {
    return buildMemeEmojiOutboxPut(
        tableName, outboxId, memeEmojiId, payload, CommerceCatalogEventType.PAYMENT_CONFIRMED, now);
  }

  public static Put buildRejectMemeEmojiOutboxPut(
      String tableName,
      String outboxId,
      String memeEmojiId,
      String payload,
      Instant now
  ) {
    return buildMemeEmojiOutboxPut(
        tableName,
        outboxId,
        memeEmojiId,
        payload,
        CommerceCatalogEventType.REJECTED,
        now);
  }

  private static Put buildMemeEmojiOutboxPut(
      String tableName,
      String outboxId,
      String memeEmojiId,
      String payload,
      CommerceCatalogEventType eventType,
      Instant now
  ) {
    requireText("tableName", tableName);
    requireText("outboxId", outboxId);
    requireText("memeEmojiId", memeEmojiId);
    requireText("payload", payload);
    Objects.requireNonNull(eventType, "eventType must not be null");
    Objects.requireNonNull(now, "now must not be null");

    String occurredAt = now.toString();
    Map<String, AttributeValue> item = new HashMap<>();
    item.put(CommerceCatalogOutboxFields.FIELD_ID, stringValue(outboxId));
    item.put(
        CommerceCatalogOutboxFields.FIELD_SOURCE_TYPE,
        stringValue(CommerceCatalogSourceType.MEME_EMOJI.name()));
    item.put(CommerceCatalogOutboxFields.FIELD_SOURCE_ID, stringValue(memeEmojiId));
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
