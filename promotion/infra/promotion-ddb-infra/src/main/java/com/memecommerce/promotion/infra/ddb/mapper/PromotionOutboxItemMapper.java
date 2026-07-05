package com.memecommerce.promotion.infra.ddb.mapper;

import com.memecommerce.promotion.infra.ddb.outbox.PromotionOutbox;
import com.memecommerce.promotion.infra.ddb.schema.PromotionOutboxDdbSchema;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public final class PromotionOutboxItemMapper {
  private PromotionOutboxItemMapper() {}

  public static Map<String, AttributeValue> toItem(PromotionOutbox outbox) {
    Map<String, AttributeValue> item = new HashMap<>();
    item.put(PromotionOutboxDdbSchema.FIELD_ID, s(outbox.getId()));
    item.put(PromotionOutboxDdbSchema.FIELD_TYPE, s(outbox.getType().getCode()));
    item.put(PromotionOutboxDdbSchema.FIELD_STATUS, s(outbox.getStatus().getCode()));
    item.put(PromotionOutboxDdbSchema.FIELD_ORDER_ID, s(outbox.getOrderId()));
    item.put(PromotionOutboxDdbSchema.FIELD_PROMOTION_ID, s(outbox.getPromotionId()));
    putStringIfNotBlank(item, PromotionOutboxDdbSchema.FIELD_ORDERED_SUB, outbox.getOrderedSub());
    item.put(PromotionOutboxDdbSchema.FIELD_IDEMPOTENCY_KEY, s(outbox.getIdempotencyKey()));
    item.put(PromotionOutboxDdbSchema.FIELD_QUANTITY, n(outbox.getQuantity()));
    item.put(PromotionOutboxDdbSchema.FIELD_PAYLOAD, s(outbox.getPayload()));
    item.put(PromotionOutboxDdbSchema.FIELD_CREATED_AT, n(outbox.getCreatedAt()));
    item.put(PromotionOutboxDdbSchema.FIELD_UPDATED_AT, n(outbox.getUpdatedAt()));
    item.put(PromotionOutboxDdbSchema.FIELD_LAST_ERROR, s(PromotionOutboxDdbSchema.EMPTY));
    return item;
  }

  private static void putStringIfNotBlank(
      Map<String, AttributeValue> item, String fieldName, String value) {
    if (value != null && !value.isBlank()) {
      item.put(fieldName, s(value));
    }
  }

  private static AttributeValue s(String value) {
    return AttributeValue.fromS(value);
  }

  private static AttributeValue n(long value) {
    return AttributeValue.fromN(Long.toString(value));
  }

  private static AttributeValue n(Instant value) {
    return n(value.toEpochMilli());
  }
}
