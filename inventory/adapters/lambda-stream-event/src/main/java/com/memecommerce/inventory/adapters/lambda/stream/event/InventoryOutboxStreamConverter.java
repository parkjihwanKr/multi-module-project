package com.memecommerce.inventory.adapters.lambda.stream.event;

import com.amazonaws.services.lambda.runtime.events.DynamodbEvent;
import com.memecommerce.inventory.port.stream.event.usecase.message.InventoryOutboxMessage;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class InventoryOutboxStreamConverter {
  private static final String FIELD_ID = "id";
  private static final String FIELD_TYPE = "type";
  private static final String FIELD_STATUS = "status";
  private static final String FIELD_ORDER_ID = "orderId";
  private static final String FIELD_PRODUCT_ID = "productId";
  private static final String FIELD_ORDERED_SUB = "orderedSub";
  private static final String FIELD_IDEMPOTENCY_KEY = "idempotencyKey";
  private static final String FIELD_QTY = "qty";
  private static final String FIELD_INVENTORY_ACTION = "inventoryAction";
  private static final String FIELD_APPLIED_DELTA = "appliedDelta";
  private static final String FIELD_INVENTORY_ROLLBACK_FAILED = "inventoryRollbackFailed";
  private static final String FIELD_HOLD_ROLLBACK_FAILED = "holdRollbackFailed";
  private static final String FIELD_PAYLOAD = "payload";
  private static final String FIELD_CREATED_AT = "createdAt";

  private InventoryOutboxStreamConverter() {}

  public static List<com.memecommerce.inventory.port.stream.event.usecase.message.InventoryStockChangedMessage> toStockChanges(DynamodbEvent event) {
    var messages = new ArrayList<com.memecommerce.inventory.port.stream.event.usecase.message.InventoryStockChangedMessage>();
    for (var record : event.getRecords()) {
      if (record.getDynamodb() == null) continue;
      var image = record.getDynamodb().getNewImage();
      if (image == null || !image.containsKey("availableQty") || !image.containsKey("reservedQty")) continue;
      var before = record.getDynamodb().getOldImage();
      if (before != null && image.get("availableQty").equals(before.get("availableQty"))
          && image.get("reservedQty").equals(before.get("reservedQty"))) continue;
      Long updatedAt = longValue(image, "updatedAt");
      messages.add(new com.memecommerce.inventory.port.stream.event.usecase.message.InventoryStockChangedMessage(
          record.getEventID(), stringValue(image, FIELD_ID), updatedAt == null ? 0L : updatedAt));
    }
    return messages;
  }

  public static List<InventoryOutboxMessage> toMessages(DynamodbEvent event) {
    if (event == null || event.getRecords() == null || event.getRecords().isEmpty()) {
      return List.of();
    }

    List<InventoryOutboxMessage> messages = new ArrayList<>();
    for (DynamodbEvent.DynamodbStreamRecord record : event.getRecords()) {
      InventoryOutboxMessage message = toMessage(record);
      if (message != null) {
        messages.add(message);
      }
    }
    return messages;
  }

  private static InventoryOutboxMessage toMessage(DynamodbEvent.DynamodbStreamRecord record) {
    Map<String, com.amazonaws.services.lambda.runtime.events.models.dynamodb.AttributeValue> image =
        record == null || record.getDynamodb() == null ? null : record.getDynamodb().getNewImage();
    if (image == null || image.isEmpty()) {
      return null;
    }
    if (image.containsKey("availableQty")) return null;
    return new InventoryOutboxMessage(
        stringValue(image, FIELD_ID), stringValue(image, FIELD_TYPE), stringValue(image, FIELD_STATUS),
        stringValue(image, FIELD_ORDER_ID), stringValue(image, FIELD_PRODUCT_ID),
        stringValue(image, FIELD_ORDERED_SUB), stringValue(image, FIELD_IDEMPOTENCY_KEY),
        longValue(image, FIELD_QTY), stringValue(image, FIELD_INVENTORY_ACTION),
        longValue(image, FIELD_APPLIED_DELTA), boolValue(image, FIELD_INVENTORY_ROLLBACK_FAILED),
        boolValue(image, FIELD_HOLD_ROLLBACK_FAILED), stringValue(image, FIELD_PAYLOAD),
        longValue(image, FIELD_CREATED_AT));
  }

  private static String stringValue(
      Map<String, com.amazonaws.services.lambda.runtime.events.models.dynamodb.AttributeValue> item,
      String fieldName) {
    var value = item.get(fieldName);
    return value == null ? null : value.getS();
  }

  private static Long longValue(
      Map<String, com.amazonaws.services.lambda.runtime.events.models.dynamodb.AttributeValue> item,
      String fieldName) {
    var value = item.get(fieldName);
    if (value == null || value.getN() == null || value.getN().isBlank()) {
      return null;
    }
    return Long.parseLong(value.getN());
  }

  private static Boolean boolValue(
      Map<String, com.amazonaws.services.lambda.runtime.events.models.dynamodb.AttributeValue> item,
      String fieldName) {
    var value = item.get(fieldName);
    return value == null ? null : value.getBOOL();
  }
}
