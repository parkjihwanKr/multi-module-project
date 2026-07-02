package com.memecommerce.reservation.infra.outbox;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public final class InventoryReservationOutboxItemMapper {
  private InventoryReservationOutboxItemMapper() {}

  public static Map<String, AttributeValue> toItem(InventoryReservationOutbox outbox) {
    Map<String, AttributeValue> item = new HashMap<>();
    item.put(InventoryReservationOutboxDdbConstants.FIELD_ID, s(outbox.getId()));
    item.put(InventoryReservationOutboxDdbConstants.FIELD_TYPE, s(outbox.getType()));
    item.put(InventoryReservationOutboxDdbConstants.FIELD_STATUS, s(outbox.getStatus()));
    item.put(InventoryReservationOutboxDdbConstants.FIELD_ORDER_ID, s(outbox.getOrderId()));
    putStringIfNotBlank(
        item, InventoryReservationOutboxDdbConstants.FIELD_PRODUCT_ID, outbox.getProductId());
    putStringIfNotBlank(
        item, InventoryReservationOutboxDdbConstants.FIELD_ORDERED_SUB, outbox.getOrderedSub());
    item.put(
        InventoryReservationOutboxDdbConstants.FIELD_IDEMPOTENCY_KEY,
        s(outbox.getIdempotencyKey()));
    item.put(InventoryReservationOutboxDdbConstants.FIELD_QTY, n(outbox.getQuantity()));
    item.put(InventoryReservationOutboxDdbConstants.FIELD_PAYLOAD, s(outbox.getPayload()));
    item.put(InventoryReservationOutboxDdbConstants.FIELD_CREATED_AT, n(outbox.getCreatedAt()));
    item.put(InventoryReservationOutboxDdbConstants.FIELD_UPDATED_AT, n(outbox.getUpdatedAt()));
    item.put(
        InventoryReservationOutboxDdbConstants.FIELD_LAST_ERROR,
        s(InventoryReservationOutboxDdbConstants.EMPTY));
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
