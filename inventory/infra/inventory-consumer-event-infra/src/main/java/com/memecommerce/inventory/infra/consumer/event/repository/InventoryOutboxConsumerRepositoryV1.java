package com.memecommerce.inventory.infra.consumer.event.repository;

import java.time.Instant;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;

/** Inventory outbox item의 소비 상태 전이만 담당한다. */
public class InventoryOutboxConsumerRepositoryV1 {
  private static final String FIELD_ID = "id";
  private static final String FIELD_STATUS = "status";
  private static final String FIELD_UPDATED_AT = "updatedAt";
  private static final String FIELD_LAST_ERROR = "lastError";

  private static final String STATUS_PENDING = "PENDING";
  private static final String STATUS_PROCESSING = "PROCESSING";
  private static final String STATUS_DONE = "DONE";
  private static final String STATUS_FAILED = "FAILED";

  private final DynamoDbClient ddbClient;
  private final String outboxTable;

  public InventoryOutboxConsumerRepositoryV1(DynamoDbClient ddbClient, String outboxTable) {
    if (ddbClient == null) {
      throw new IllegalArgumentException("ddbClient is required");
    }
    if (outboxTable == null || outboxTable.isBlank()) {
      throw new IllegalArgumentException("outboxTable is required");
    }
    this.ddbClient = ddbClient;
    this.outboxTable = outboxTable;
  }

  public boolean tryMarkProcessing(String outboxId, Instant now) {
    return tryMarkProcessing(outboxId, now, false);
  }

  public boolean tryMarkProcessing(String outboxId, Instant now, boolean recoverExpiredProcessing) {
    Map<String, AttributeValue> values = new java.util.HashMap<>(Map.of(
        ":pending", s(STATUS_PENDING), ":failed", s(STATUS_FAILED),
        ":processing", s(STATUS_PROCESSING), ":now", n(now)));
    String condition = "attribute_exists(#id) AND (#st = :pending OR #st = :failed";
    if (recoverExpiredProcessing) {
      condition += " OR (#st = :processing AND #updatedAt < :leaseExpired)";
      values.put(":leaseExpired", n(now.minusSeconds(120)));
    }
    condition += ")";
    try {
      ddbClient.updateItem(
          UpdateItemRequest.builder()
              .tableName(outboxTable)
              .key(key(outboxId))
              .conditionExpression(condition)
              .updateExpression("SET #st = :processing, #updatedAt = :now")
              .expressionAttributeNames(
                  Map.of("#id", FIELD_ID, "#st", FIELD_STATUS, "#updatedAt", FIELD_UPDATED_AT))
              .expressionAttributeValues(values)
              .build());
      return true;
    } catch (ConditionalCheckFailedException e) {
      return false;
    }
  }

  public void markDone(String outboxId, Instant now) {
    markStatus(outboxId, STATUS_DONE, null, now);
  }

  public void markFailed(String outboxId, String error, Instant now) {
    markStatus(outboxId, STATUS_FAILED, error, now);
  }

  private void markStatus(String outboxId, String status, String error, Instant now) {
    boolean hasError = error != null && !error.isBlank();
    ddbClient.updateItem(
        UpdateItemRequest.builder()
            .tableName(outboxTable)
            .key(key(outboxId))
            .updateExpression(
                hasError
                    ? "SET #st = :status, #updatedAt = :now, #lastError = :error"
                    : "SET #st = :status, #updatedAt = :now")
            .expressionAttributeNames(
                hasError
                    ? Map.of(
                        "#st", FIELD_STATUS,
                        "#updatedAt", FIELD_UPDATED_AT,
                        "#lastError", FIELD_LAST_ERROR)
                    : Map.of("#st", FIELD_STATUS, "#updatedAt", FIELD_UPDATED_AT))
            .expressionAttributeValues(
                hasError
                    ? Map.of(":status", s(status), ":now", n(now), ":error", s(trim(error)))
                    : Map.of(":status", s(status), ":now", n(now)))
            .build());
  }

  private Map<String, AttributeValue> key(String outboxId) {
    return Map.of(FIELD_ID, s(outboxId));
  }

  private static AttributeValue s(String value) {
    return AttributeValue.fromS(value == null ? "" : value);
  }

  private static AttributeValue n(Instant value) {
    return AttributeValue.fromN(Long.toString(value.toEpochMilli()));
  }

  private static String trim(String value) {
    return value.length() <= 500 ? value : value.substring(0, 500);
  }
}
