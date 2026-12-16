package com.memecommerce.inventory.infra.export.repository;

import com.memecommerce.inventory.port.export.usecase.command.InventoryOrderTxnCommand;
import com.memecommerce.platform.aws.ddb.transaction.DdbAtomicWrite;
import java.util.HashMap;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItem;
import software.amazon.awssdk.services.dynamodb.model.Update;

public final class InventoryOrderTxnDdbAdapterV1 {
  private final DynamoDbClient ddb;
  private final String inventory;
  private final String burstInventory;
  private final String generalInventory;

  public InventoryOrderTxnDdbAdapterV1(DynamoDbClient ddb, String inventory,
      String burstInventory, String generalInventory) {
    this.ddb = ddb;
    this.inventory = inventory;
    this.burstInventory = burstInventory;
    this.generalInventory = generalInventory;
  }

  public DdbAtomicWrite plan(InventoryOrderTxnCommand command) {
    boolean burst = "BURST".equals(command.storageScope());
    String table = burst && burstInventory != null ? burstInventory : inventory;
    boolean scoped = burst && command.campaignId() != null;
    boolean refund = "REFUND".equals(command.action());
    if (refund && scoped && generalInventory != null) {
      var pool = ddb.getItem(GetItemRequest.builder().tableName(table)
          .key(Map.of("id", s(command.inventoryId()))).consistentRead(true).build()).item();
      if (!command.campaignId().equals(pool.getOrDefault("campaignId", s("")).s())) {
        table = generalInventory;
        scoped = false;
      }
    }
    if (table == null || table.isBlank()) throw new IllegalStateException("재고 테이블 설정이 필요합니다.");
    boolean reserve = "RESERVE".equals(command.action());
    boolean consume = "CONSUME".equals(command.action());
    String expression = refund
        ? "SET availableQty = availableQty + :qty, totalQty = totalQty + :qty, updatedAt = :now ADD ver :one"
        : reserve
            ? "SET availableQty = availableQty - :qty, reservedQty = reservedQty + :qty, updatedAt = :now ADD ver :one"
            : consume
                ? "SET totalQty = totalQty - :qty, reservedQty = reservedQty - :qty, updatedAt = :now ADD ver :one"
                : "SET availableQty = availableQty + :qty, reservedQty = reservedQty - :qty, updatedAt = :now ADD ver :one";
    String condition = "attribute_exists(id)";
    if (!refund) condition += " AND " + (reserve ? "availableQty" : "reservedQty") + " >= :qty";
    if (consume) condition += " AND totalQty >= :qty";
    if (scoped) condition += " AND campaignId = :campaign";
    var values = new HashMap<>(Map.of(":qty", n(command.quantity()),
        ":now", n(command.now().toEpochMilli()), ":one", n(1)));
    if (scoped) values.put(":campaign", s(command.campaignId()));
    return new DdbAtomicWrite(TransactWriteItem.builder().update(Update.builder().tableName(table)
        .key(Map.of("id", s(command.inventoryId()))).conditionExpression(condition)
        .updateExpression(expression).expressionAttributeValues(values).build()).build());
  }

  private static AttributeValue s(String value) { return AttributeValue.fromS(value); }
  private static AttributeValue n(long value) { return AttributeValue.fromN(Long.toString(value)); }
}
