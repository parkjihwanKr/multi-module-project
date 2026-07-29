package com.memecommerce.inventory.infra.consumer.event.repository;

import java.time.Instant;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.Put;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItem;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsRequest;
import software.amazon.awssdk.services.dynamodb.model.TransactionCanceledException;
import software.amazon.awssdk.services.dynamodb.model.Update;

/** Reservation BC에서 수신한 재고 반환 이벤트를 정확히 한 번 적용한다. */
public final class InventoryReservationReleaseInboxRepositoryV1 {
  private static final String PRODUCT_ID = "productId";
  private static final String AVAILABLE_QTY = "availableQty";
  private static final String RESERVED_QTY = "reservedQty";
  private static final String UPDATED_AT = "updatedAt";
  private static final String INBOX_ID = "id";
  private static final String PROCESSED_AT = "processedAt";

  private final DynamoDbClient dynamoDbClient;
  private final String inventoryTable;
  private final String inboxTable;

  public InventoryReservationReleaseInboxRepositoryV1(
      DynamoDbClient dynamoDbClient, String inventoryTable, String inboxTable) {
    this.dynamoDbClient = dynamoDbClient;
    this.inventoryTable = inventoryTable;
    this.inboxTable = inboxTable;
  }

  public boolean releaseIfAbsent(String eventId, String productId, long quantity, Instant now) {
    Update releaseInventory = Update.builder()
        .tableName(inventoryTable)
        .key(Map.of(PRODUCT_ID, AttributeValue.fromS(productId)))
        .updateExpression(
            "SET #availableQty = #availableQty + :qty, #updatedAt = :now ADD #reservedQty :negativeQty")
        .conditionExpression("attribute_exists(#productId) AND #reservedQty >= :qty")
        .expressionAttributeNames(
            Map.of(
                "#productId", PRODUCT_ID,
                "#availableQty", AVAILABLE_QTY,
                "#reservedQty", RESERVED_QTY,
                "#updatedAt", UPDATED_AT))
        .expressionAttributeValues(
            Map.of(
                ":qty", n(quantity),
                ":negativeQty", n(-quantity),
                ":now", n(now.toEpochMilli())))
        .build();
    Put recordInbox = Put.builder()
        .tableName(inboxTable)
        .item(Map.of(INBOX_ID, AttributeValue.fromS(eventId), PROCESSED_AT, n(now.toEpochMilli())))
        .conditionExpression("attribute_not_exists(#id)")
        .expressionAttributeNames(Map.of("#id", INBOX_ID))
        .build();

    try {
      dynamoDbClient.transactWriteItems(
          TransactWriteItemsRequest.builder()
              .transactItems(
                  TransactWriteItem.builder().update(releaseInventory).build(),
                  TransactWriteItem.builder().put(recordInbox).build())
              .build());
      return true;
    } catch (TransactionCanceledException e) {
      return dynamoDbClient
          .getItem(request -> request.tableName(inboxTable).key(Map.of(INBOX_ID, AttributeValue.fromS(eventId))))
          .hasItem();
    }
  }

  private static AttributeValue n(long value) {
    return AttributeValue.fromN(Long.toString(value));
  }
}
