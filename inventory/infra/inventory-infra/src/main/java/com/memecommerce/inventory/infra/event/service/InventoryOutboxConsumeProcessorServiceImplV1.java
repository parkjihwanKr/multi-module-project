package com.memecommerce.inventory.infra.event.service;

import com.memecommerce.inventory.port.event.service.InventoryOutboxConsumeProcessorServiceV1;
import com.memecommerce.inventory.port.event.usecase.message.InventoryOutboxMessage;
import com.memecommerce.inventory.port.export.InventoryCommandOutboundPortV1;
import com.memecommerce.inventory.port.usecase.command.RestockInventoryCommand;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;

public class InventoryOutboxConsumeProcessorServiceImplV1
    implements InventoryOutboxConsumeProcessorServiceV1 {
  private static final String FIELD_ID = "id";
  private static final String FIELD_STATUS = "status";
  private static final String FIELD_UPDATED_AT = "updatedAt";
  private static final String FIELD_LAST_ERROR = "lastError";

  private static final String STATUS_PENDING = "PENDING";
  private static final String STATUS_PROCESSING = "PROCESSING";
  private static final String STATUS_DONE = "DONE";
  private static final String STATUS_FAILED = "FAILED";

  private static final String TYPE_CONFIRM_PAYMENT = "INVENTORY_CONFIRM_PAYMENT";
  private static final String TYPE_PREPARE = "INVENTORY_PREPARE";
  private static final String TYPE_COMPENSATE_PREPARE = "INVENTORY_COMPENSATE_PREPARE";
  private static final String TYPE_REFUND = "INVENTORY_REFUND";
  private static final String ACTION_INCREASE_RESERVED = "INCREASE_RESERVED";
  private static final String ACTION_DECREASE_RESERVED = "DECREASE_RESERVED";

  private final InventoryCommandOutboundPortV1 inventoryCommandOutboundPort;
  private final DynamoDbClient ddb;
  private final String outboxTable;

  public InventoryOutboxConsumeProcessorServiceImplV1(
      InventoryCommandOutboundPortV1 inventoryCommandOutboundPort,
      DynamoDbClient ddb,
      String outboxTable) {
    if (inventoryCommandOutboundPort == null) {
      throw new IllegalArgumentException("inventoryCommandOutboundPort is required");
    }
    if (ddb == null) {
      throw new IllegalArgumentException("ddb is required");
    }
    if (outboxTable == null || outboxTable.isBlank()) {
      throw new IllegalArgumentException("outboxTable is required");
    }
    this.inventoryCommandOutboundPort = inventoryCommandOutboundPort;
    this.ddb = ddb;
    this.outboxTable = outboxTable;
  }

  @Override
  public void consume(InventoryOutboxMessage message) {
    if (message == null || message.id() == null || message.id().isBlank()) {
      throw new IllegalArgumentException("inventory outbox id is required");
    }
    if (!tryMarkProcessing(message.id())) {
      return;
    }

    try {
      switch (message.type()) {
        case TYPE_PREPARE -> applyPrepareInventory(message);
        case TYPE_CONFIRM_PAYMENT ->
            inventoryCommandOutboundPort.consume(message.productId(), positiveQty(message));
        case TYPE_COMPENSATE_PREPARE -> releaseIfPositive(message);
        case TYPE_REFUND ->
            inventoryCommandOutboundPort.restock(
                RestockInventoryCommand.of(
                    requireNonBlank("productId", message.productId()),
                    positiveQty(message),
                    requireNonBlank("idempotencyKey", message.idempotencyKey())));
        default -> throw new IllegalArgumentException("Unsupported inventory outbox type: " + message.type());
      }
      markDone(message.id());
    } catch (Exception e) {
      markFailed(message.id(), e.getMessage());
      throw e;
    }
  }

  private void releaseIfPositive(InventoryOutboxMessage message) {
    Long qty = message.qty();
    if (qty == null || qty <= 0L) {
      return;
    }
    inventoryCommandOutboundPort.release(message.productId(), qty);
  }

  private void applyPrepareInventory(InventoryOutboxMessage message) {
    long delta = message.appliedDelta() == null ? positiveQty(message) : message.appliedDelta();
    String action = requireNonBlank("inventoryAction", message.inventoryAction());
    if (ACTION_INCREASE_RESERVED.equals(action)) {
      inventoryCommandOutboundPort.reserved(
          com.memecommerce.inventory.port.usecase.command.ReserveInventoryCommand.of(
              requireNonBlank("productId", message.productId()), delta));
      return;
    }
    if (ACTION_DECREASE_RESERVED.equals(action)) {
      inventoryCommandOutboundPort.release(requireNonBlank("productId", message.productId()), delta);
      return;
    }
    throw new IllegalArgumentException("Unsupported prepare inventory action: " + action);
  }

  private boolean tryMarkProcessing(String outboxId) {
    try {
      ddb.updateItem(
          UpdateItemRequest.builder()
              .tableName(outboxTable)
              .key(key(outboxId))
              .conditionExpression("attribute_exists(#id) AND (#st = :pending OR #st = :failed)")
              .updateExpression("SET #st = :processing, #updatedAt = :now")
              .expressionAttributeNames(
                  Map.of("#id", FIELD_ID, "#st", FIELD_STATUS, "#updatedAt", FIELD_UPDATED_AT))
              .expressionAttributeValues(
                  Map.of(
                      ":pending", s(STATUS_PENDING),
                      ":failed", s(STATUS_FAILED),
                      ":processing", s(STATUS_PROCESSING),
                      ":now", n(System.currentTimeMillis())))
              .build());
      return true;
    } catch (ConditionalCheckFailedException e) {
      return false;
    }
  }

  private void markDone(String outboxId) {
    markStatus(outboxId, STATUS_DONE, null);
  }

  private void markFailed(String outboxId, String error) {
    markStatus(outboxId, STATUS_FAILED, error);
  }

  private void markStatus(String outboxId, String status, String error) {
    UpdateItemRequest.Builder builder =
        UpdateItemRequest.builder()
            .tableName(outboxTable)
            .key(key(outboxId))
            .updateExpression(
                error == null
                    ? "SET #st = :status, #updatedAt = :now"
                    : "SET #st = :status, #updatedAt = :now, #lastError = :error")
            .expressionAttributeNames(
                error == null
                    ? Map.of("#st", FIELD_STATUS, "#updatedAt", FIELD_UPDATED_AT)
                    : Map.of(
                        "#st",
                        FIELD_STATUS,
                        "#updatedAt",
                        FIELD_UPDATED_AT,
                        "#lastError",
                        FIELD_LAST_ERROR))
            .expressionAttributeValues(
                error == null
                    ? Map.of(":status", s(status), ":now", n(System.currentTimeMillis()))
                    : Map.of(
                        ":status",
                        s(status),
                        ":now",
                        n(System.currentTimeMillis()),
                        ":error",
                        s(trim(error))));
    ddb.updateItem(builder.build());
  }

  private long positiveQty(InventoryOutboxMessage message) {
    Long qty = message.qty();
    if (qty == null || qty <= 0L) {
      throw new IllegalArgumentException("qty must be positive");
    }
    return qty;
  }

  private String requireNonBlank(String fieldName, String value) {
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException(fieldName + " is required");
    }
    return value;
  }

  private Map<String, AttributeValue> key(String outboxId) {
    return Map.of(FIELD_ID, s(outboxId));
  }

  private static AttributeValue s(String value) {
    return AttributeValue.fromS(value == null ? "" : value);
  }

  private static AttributeValue n(long value) {
    return AttributeValue.fromN(Long.toString(value));
  }

  private static String trim(String value) {
    if (value == null) {
      return "";
    }
    return value.length() <= 500 ? value : value.substring(0, 500);
  }
}
