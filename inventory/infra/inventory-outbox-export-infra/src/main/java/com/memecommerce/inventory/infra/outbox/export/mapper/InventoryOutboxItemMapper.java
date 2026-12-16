package com.memecommerce.inventory.infra.outbox.export.mapper;

import com.memecommerce.inventory.infra.outbox.export.constants.InventoryOutboxDdbConstants;
import com.memecommerce.inventory.infra.outbox.export.entity.InventoryOutbox;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public final class InventoryOutboxItemMapper {
  private InventoryOutboxItemMapper() {}

  public static Map<String, AttributeValue> toItem(InventoryOutbox outbox) {
    Map<String, AttributeValue> item = new HashMap<>();
    item.put(InventoryOutboxDdbConstants.FIELD_ID, s(outbox.getId()));
    item.put(InventoryOutboxDdbConstants.FIELD_TYPE, s(outbox.getType()));
    item.put(InventoryOutboxDdbConstants.FIELD_STATUS, s(outbox.getStatus()));
    item.put(InventoryOutboxDdbConstants.FIELD_ORDER_ID, s(outbox.getOrderId()));
    item.put(InventoryOutboxDdbConstants.FIELD_PRODUCT_ID, s(outbox.getProductId()));
    putStringIfNotBlank(
        item, InventoryOutboxDdbConstants.FIELD_ORDERED_SUB, outbox.getOrderedSub());
    item.put(InventoryOutboxDdbConstants.FIELD_IDEMPOTENCY_KEY, s(outbox.getIdempotencyKey()));
    item.put(InventoryOutboxDdbConstants.FIELD_QTY, n(outbox.getQuantity()));
    putStringIfNotBlank(
        item, InventoryOutboxDdbConstants.FIELD_INVENTORY_ACTION, outbox.getInventoryAction());
    item.put(InventoryOutboxDdbConstants.FIELD_APPLIED_DELTA, n(outbox.getAppliedDelta()));
    item.put(
        InventoryOutboxDdbConstants.FIELD_INVENTORY_ROLLBACK_FAILED,
        AttributeValue.fromBool(outbox.isInventoryRollbackFailed()));
    item.put(
        InventoryOutboxDdbConstants.FIELD_HOLD_ROLLBACK_FAILED,
        AttributeValue.fromBool(outbox.isHoldRollbackFailed()));
    item.put(InventoryOutboxDdbConstants.FIELD_PAYLOAD, s(outbox.getPayload()));
    item.put(InventoryOutboxDdbConstants.FIELD_CREATED_AT, n(outbox.getCreatedAt()));
    item.put(InventoryOutboxDdbConstants.FIELD_UPDATED_AT, n(outbox.getUpdatedAt()));
    item.put(InventoryOutboxDdbConstants.FIELD_LAST_ERROR, s(InventoryOutboxDdbConstants.EMPTY));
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
