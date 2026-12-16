package com.memecommerce.product.infra.consumer.event.repository;

import com.memecommerce.product.domain.exception.ProductCustomException;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;

public class ProductConsumerEventDdbAdapterV1 {
  private static final String FIELD_ID = "id";
  private static final String FIELD_STATUS = "status";
  private static final String FIELD_UPDATED_AT = "updatedAt";
  private static final String FIELD_RETRY_COUNT = "retryCount";
  private static final String FIELD_LAST_ERROR = "lastError";

  private static final String STATUS_PENDING = "PENDING";
  private static final String STATUS_PROCESSING = "PROCESSING";
  private static final String STATUS_DONE = "DONE";
  private static final String STATUS_FAILED = "FAILED";
  private static final int MAX_RETRY_COUNT = 5;
  private static final int MAX_ERROR_LENGTH = 500;

  private final DynamoDbClient dynamoDbClient;
  private final String productOutboxTable;

  public ProductConsumerEventDdbAdapterV1(
      DynamoDbClient dynamoDbClient, String productOutboxTable) {
    this.dynamoDbClient = Objects.requireNonNull(dynamoDbClient);
    this.productOutboxTable = requireText("productOutboxTable", productOutboxTable);
  }

  public boolean tryMarkProcessing(String outboxId, Instant now) {
    requireText("outboxId", outboxId);
    Objects.requireNonNull(now);

    try {
      dynamoDbClient.updateItem(
          UpdateItemRequest.builder()
              .tableName(productOutboxTable)
              .key(key(outboxId))
              .updateExpression(
                  "SET #status = :processing, #updatedAt = :updatedAt, #lastError = :empty "
                      + "ADD #retryCount :one")
              .conditionExpression(
                  "attribute_exists(#id) AND (#status = :pending OR (#status = :failed AND"
                      + " #retryCount < :maxRetryCount))")
              .expressionAttributeNames(processingAttributeNames())
              .expressionAttributeValues(
                  Map.of(
                      ":processing", AttributeValue.fromS(STATUS_PROCESSING),
                      ":pending", AttributeValue.fromS(STATUS_PENDING),
                      ":failed", AttributeValue.fromS(STATUS_FAILED),
                      ":maxRetryCount", AttributeValue.fromN(Integer.toString(MAX_RETRY_COUNT)),
                      ":updatedAt", AttributeValue.fromN(Long.toString(now.toEpochMilli())),
                      ":empty", AttributeValue.fromS(""),
                      ":one", AttributeValue.fromN("1")))
              .build());
      return true;
    } catch (ConditionalCheckFailedException e) {
      return false;
    }
  }

  public void markDone(String outboxId, Instant now) {
    updateStatus(outboxId, STATUS_DONE, null, now);
  }

  public void markFailed(String outboxId, String errorMessage, Instant now) {
    updateStatus(outboxId, STATUS_FAILED, normalizeError(errorMessage), now);
  }

  private void updateStatus(String outboxId, String status, String errorMessage, Instant now) {
    requireText("outboxId", outboxId);
    Objects.requireNonNull(now);

    Map<String, AttributeValue> values = new HashMap<>();
    values.put(":nextStatus", AttributeValue.fromS(status));
    values.put(":processing", AttributeValue.fromS(STATUS_PROCESSING));
    values.put(":updatedAt", AttributeValue.fromN(Long.toString(now.toEpochMilli())));

    String updateExpression = "SET #status = :nextStatus, #updatedAt = :updatedAt";
    if (errorMessage != null) {
      updateExpression += ", #lastError = :lastError";
      values.put(":lastError", AttributeValue.fromS(errorMessage));
    }

    dynamoDbClient.updateItem(
        UpdateItemRequest.builder()
            .tableName(productOutboxTable)
            .key(key(outboxId))
            .updateExpression(updateExpression)
            .conditionExpression("attribute_exists(#id) AND #status = :processing")
            .expressionAttributeNames(statusAttributeNames(errorMessage != null))
            .expressionAttributeValues(values)
            .build());
  }

  private static Map<String, AttributeValue> key(String outboxId) {
    return Map.of(FIELD_ID, AttributeValue.fromS(outboxId));
  }

  private static Map<String, String> processingAttributeNames() {
    return Map.of(
        "#id", FIELD_ID,
        "#status", FIELD_STATUS,
        "#updatedAt", FIELD_UPDATED_AT,
        "#retryCount", FIELD_RETRY_COUNT,
        "#lastError", FIELD_LAST_ERROR);
  }

  private static Map<String, String> statusAttributeNames(boolean includeLastError) {
    if (includeLastError) {
      return Map.of(
          "#id", FIELD_ID,
          "#status", FIELD_STATUS,
          "#updatedAt", FIELD_UPDATED_AT,
          "#lastError", FIELD_LAST_ERROR);
    }
    return Map.of(
        "#id", FIELD_ID,
        "#status", FIELD_STATUS,
        "#updatedAt", FIELD_UPDATED_AT);
  }

  private static String normalizeError(String errorMessage) {
    String normalized =
        errorMessage == null || errorMessage.isBlank()
            ? "Product consumer event failed"
            : errorMessage;
    if (normalized.length() <= MAX_ERROR_LENGTH) {
      return normalized;
    }
    return normalized.substring(0, MAX_ERROR_LENGTH);
  }

  private static String requireText(String fieldName, String value) {
    if (value == null || value.isBlank()) {
      throw ProductCustomException.invalidArgument(fieldName + " must not be blank");
    }
    return value;
  }
}
