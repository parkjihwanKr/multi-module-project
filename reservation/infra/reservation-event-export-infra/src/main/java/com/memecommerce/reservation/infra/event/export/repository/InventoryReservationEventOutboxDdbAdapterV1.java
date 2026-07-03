package com.memecommerce.reservation.infra.event.export.repository;

import com.memecommerce.reservation.infra.event.export.record.InventoryReservationEventOutboxItem;
import com.memecommerce.reservation.infra.event.export.ddb.schema.InventoryReservationOutboxDdbSchema;
import java.time.Instant;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;

public class InventoryReservationEventOutboxDdbAdapterV1 {
  private final DynamoDbClient ddb;
  private final String table;

  public InventoryReservationEventOutboxDdbAdapterV1(DynamoDbClient ddb, String table) {
    if (ddb == null) {
      throw new IllegalArgumentException("ddb is required");
    }
    if (table == null || table.isBlank()) {
      throw new IllegalArgumentException("table is required");
    }
    this.ddb = ddb;
    this.table = table;
  }

  public void putIfAbsent(InventoryReservationEventOutboxItem item) {
    if (item == null) {
      throw new IllegalArgumentException("item is required");
    }
    try {
      ddb.putItem(
          PutItemRequest.builder()
              .tableName(table)
              .item(toDdbItem(item))
              .conditionExpression("attribute_not_exists(#id)")
              .expressionAttributeNames(Map.of("#id", InventoryReservationOutboxDdbSchema.FIELD_ID))
              .build());
    } catch (ConditionalCheckFailedException ignored) {
      // 동일 outbox 재발행은 기존 항목을 기준으로 후속 처리한다.
    }
  }

  private static Map<String, AttributeValue> toDdbItem(InventoryReservationEventOutboxItem item) {
    Instant now = item.createdAt();
    return Map.ofEntries(
        Map.entry(InventoryReservationOutboxDdbSchema.FIELD_ID, s(item.id())),
        Map.entry(InventoryReservationOutboxDdbSchema.FIELD_TYPE, s(item.type())),
        Map.entry(InventoryReservationOutboxDdbSchema.FIELD_STATUS, s(InventoryReservationOutboxDdbSchema.STATUS_PENDING)),
        Map.entry(InventoryReservationOutboxDdbSchema.FIELD_ORDER_ID, s(item.orderId())),
        Map.entry(InventoryReservationOutboxDdbSchema.FIELD_PRODUCT_ID, s(item.productId())),
        Map.entry(InventoryReservationOutboxDdbSchema.FIELD_ORDERED_SUB, s(item.orderedSub())),
        Map.entry(InventoryReservationOutboxDdbSchema.FIELD_IDEMPOTENCY_KEY, s(item.idempotencyKey())),
        Map.entry(InventoryReservationOutboxDdbSchema.FIELD_QTY, n(item.quantity())),
        Map.entry(InventoryReservationOutboxDdbSchema.FIELD_PAYLOAD, s(item.payload())),
        Map.entry(InventoryReservationOutboxDdbSchema.FIELD_CREATED_AT, n(now.toEpochMilli())),
        Map.entry(InventoryReservationOutboxDdbSchema.FIELD_UPDATED_AT, n(now.toEpochMilli())),
        Map.entry(InventoryReservationOutboxDdbSchema.FIELD_LAST_ERROR, s(InventoryReservationOutboxDdbSchema.EMPTY)));
  }

  private static AttributeValue s(String value) {
    return AttributeValue.fromS(value == null ? InventoryReservationOutboxDdbSchema.EMPTY : value);
  }

  private static AttributeValue n(long value) {
    return AttributeValue.fromN(Long.toString(value));
  }
}
