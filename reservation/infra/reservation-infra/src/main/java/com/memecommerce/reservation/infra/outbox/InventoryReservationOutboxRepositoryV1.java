package com.memecommerce.reservation.infra.outbox;

import com.memecommerce.reservation.domain.exception.InventoryReservationCustomException;
import com.memecommerce.reservation.domain.exception.InventoryReservationExceptionCode;
import java.time.Instant;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;

public class InventoryReservationOutboxRepositoryV1 {
  private static final String STATUS_PROCESSING = "PROCESSING";
  private static final String STATUS_DONE = "DONE";
  private static final String STATUS_FAILED = "FAILED";

  private final DynamoDbClient ddb;
  private final String table;

  public InventoryReservationOutboxRepositoryV1(DynamoDbClient ddb, String table) {
    if (ddb == null) {
      throw new InventoryReservationCustomException(
          InventoryReservationExceptionCode.REQUIRED_FIELDS, "ddb");
    }
    if (table == null || table.isBlank()) {
      throw new InventoryReservationCustomException(
          InventoryReservationExceptionCode.REQUIRED_FIELDS, "table");
    }
    this.ddb = ddb;
    this.table = table;
  }

  public void putIfAbsent(InventoryReservationOutbox outbox) {
    if (outbox == null) {
      throw new InventoryReservationCustomException(
          InventoryReservationExceptionCode.REQUIRED_FIELDS, "outbox");
    }

    PutItemRequest request =
        PutItemRequest.builder()
            .tableName(table)
            .item(InventoryReservationOutboxItemMapper.toItem(outbox))
            .conditionExpression(
                InventoryReservationOutboxDdbConstants.CONDITION_ATTRIBUTE_NOT_EXISTS_ID)
            .expressionAttributeNames(
                Map.of(
                    InventoryReservationOutboxDdbConstants.NAME_ID,
                    InventoryReservationOutboxDdbConstants.FIELD_ID))
            .build();

    try {
      ddb.putItem(request);
    } catch (ConditionalCheckFailedException ignored) {
      // 1) 동일 이벤트 재시도는 기존 outbox를 기준으로 후속 처리한다.
    }
  }

  public boolean tryMarkProcessing(String outboxId, Instant now) {
    try {
      ddb.updateItem(
          UpdateItemRequest.builder()
              .tableName(table)
              .key(key(outboxId))
              .conditionExpression("attribute_exists(#id) AND (#st = :pending OR #st = :failed)")
              .updateExpression("SET #st = :processing, #updatedAt = :now")
              .expressionAttributeNames(
                  Map.of(
                      "#id",
                      InventoryReservationOutboxDdbConstants.FIELD_ID,
                      "#st",
                      InventoryReservationOutboxDdbConstants.FIELD_STATUS,
                      "#updatedAt",
                      InventoryReservationOutboxDdbConstants.FIELD_UPDATED_AT))
              .expressionAttributeValues(
                  Map.of(
                      ":pending",
                      s(InventoryReservationOutboxDdbConstants.STATUS_PENDING),
                      ":failed",
                      s(STATUS_FAILED),
                      ":processing",
                      s(STATUS_PROCESSING),
                      ":now",
                      n(toEpochMillis(now))))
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
    UpdateItemRequest.Builder builder =
        UpdateItemRequest.builder()
            .tableName(table)
            .key(key(outboxId))
            .updateExpression(
                error == null
                    ? "SET #st = :status, #updatedAt = :now"
                    : "SET #st = :status, #updatedAt = :now, #lastError = :error")
            .expressionAttributeNames(
                error == null
                    ? Map.of(
                        "#st",
                        InventoryReservationOutboxDdbConstants.FIELD_STATUS,
                        "#updatedAt",
                        InventoryReservationOutboxDdbConstants.FIELD_UPDATED_AT)
                    : Map.of(
                        "#st",
                        InventoryReservationOutboxDdbConstants.FIELD_STATUS,
                        "#updatedAt",
                        InventoryReservationOutboxDdbConstants.FIELD_UPDATED_AT,
                        "#lastError",
                        InventoryReservationOutboxDdbConstants.FIELD_LAST_ERROR))
            .expressionAttributeValues(
                error == null
                    ? Map.of(":status", s(status), ":now", n(toEpochMillis(now)))
                    : Map.of(
                        ":status",
                        s(status),
                        ":now",
                        n(toEpochMillis(now)),
                        ":error",
                        s(trim(error))));
    ddb.updateItem(builder.build());
  }

  private Map<String, AttributeValue> key(String outboxId) {
    return Map.of(InventoryReservationOutboxDdbConstants.FIELD_ID, s(outboxId));
  }

  private static AttributeValue s(String value) {
    return AttributeValue.fromS(value == null ? "" : value);
  }

  private static AttributeValue n(long value) {
    return AttributeValue.fromN(Long.toString(value));
  }

  private static long toEpochMillis(Instant now) {
    return now == null ? System.currentTimeMillis() : now.toEpochMilli();
  }

  private static String trim(String value) {
    if (value == null) {
      return "";
    }
    return value.length() <= 500 ? value : value.substring(0, 500);
  }
}
