package com.memecommerce.promotion.infra.consumer.event.adapter;

import com.memecommerce.promotion.domain.entity.PromotionStatus;
import com.memecommerce.promotion.domain.entity.PromotionSummary;
import com.memecommerce.promotion.domain.exception.PromotionCustomException;
import com.memecommerce.promotion.domain.exception.PromotionExceptionCode;
import com.memecommerce.promotion.infra.ddb.constants.PromotionDdbExpressions;
import com.memecommerce.promotion.infra.ddb.constants.PromotionOutboxDdbExpressions;
import com.memecommerce.promotion.infra.ddb.schema.PromotionDdbSchema;
import com.memecommerce.promotion.infra.ddb.schema.PromotionOutboxDdbSchema;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItem;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsRequest;
import software.amazon.awssdk.services.dynamodb.model.TransactionCanceledException;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;

public class PromotionConsumerEventDdbAdapterV1 {
  private final DynamoDbClient dynamoDbClient;
  private final String promotionTable;
  private final String outboxTable;

  public PromotionConsumerEventDdbAdapterV1(
      DynamoDbClient dynamoDbClient, String promotionTable, String outboxTable) {
    this.dynamoDbClient = dynamoDbClient;
    this.promotionTable = promotionTable;
    this.outboxTable = outboxTable;
  }

  public boolean tryMarkOutboxProcessing(String outboxId, Instant now) {
    try {
      dynamoDbClient.updateItem(UpdateItemRequest.builder()
          .tableName(outboxTable)
          .key(outboxKey(outboxId))
          .updateExpression(PromotionOutboxDdbExpressions.updateProcessing())
          .conditionExpression(PromotionOutboxDdbExpressions.conditionPending())
          .expressionAttributeNames(PromotionOutboxDdbExpressions.namesForStatusUpdate())
          .expressionAttributeValues(Map.of(
              PromotionOutboxDdbExpressions.VALUE_PENDING,
              s(PromotionOutboxDdbSchema.STATUS_PENDING),
              PromotionOutboxDdbExpressions.VALUE_PROCESSING,
              s(PromotionOutboxDdbSchema.STATUS_PROCESSING),
              PromotionOutboxDdbExpressions.VALUE_NOW,
              n(now.toEpochMilli())))
          .build());
      return true;
    } catch (ConditionalCheckFailedException e) {
      return false;
    }
  }

  public void markOutboxDone(String outboxId, Instant now) {
    updateOutboxStatusRequired(
        outboxId,
        PromotionOutboxDdbExpressions.updateDone(),
        PromotionOutboxDdbExpressions.namesForStatusUpdate(),
        Map.of(
            PromotionOutboxDdbExpressions.VALUE_DONE,
            s(PromotionOutboxDdbSchema.STATUS_DONE),
            PromotionOutboxDdbExpressions.VALUE_NOW,
            n(now.toEpochMilli())));
  }

  public void markOutboxFailed(String outboxId, String reason, Instant now) {
    updateOutboxStatusRequired(
        outboxId,
        PromotionOutboxDdbExpressions.updateFailed(),
        PromotionOutboxDdbExpressions.namesForFailedUpdate(),
        Map.of(
            PromotionOutboxDdbExpressions.VALUE_FAILED,
            s(PromotionOutboxDdbSchema.STATUS_FAILED),
            PromotionOutboxDdbExpressions.VALUE_LAST_ERROR,
            s(reason == null ? PromotionOutboxDdbSchema.EMPTY : reason),
            PromotionOutboxDdbExpressions.VALUE_NOW,
            n(now.toEpochMilli())));
  }

  public void markPromotionStatus(String promotionId, String nextStatus, Instant now) {
    PromotionStatus targetStatus = PromotionStatus.fromCode(nextStatus);
    Map<String, AttributeValue> current = findPromotionItem(promotionId);
    PromotionStatus fromStatus = PromotionStatus.fromCode(stringValue(current, PromotionDdbSchema.FIELD_STATUS));
    String userSub = stringValue(current, PromotionDdbSchema.FIELD_USER_SUB);

    if (fromStatus == targetStatus) {
      return;
    }

    try {
      List<TransactWriteItem> items = new ArrayList<>();
      items.add(TransactWriteItem.builder()
          .update(buildPromotionStatusUpdate(promotionId, fromStatus, targetStatus, now))
          .build());
      items.add(TransactWriteItem.builder()
          .update(buildPromotionSummaryStatusTransitionUpdate(userSub, fromStatus, targetStatus, now))
          .build());

      dynamoDbClient.transactWriteItems(
          TransactWriteItemsRequest.builder().transactItems(items).build());
    } catch (TransactionCanceledException | ConditionalCheckFailedException e) {
      Map<String, AttributeValue> latest = findPromotionItem(promotionId);
      PromotionStatus latestStatus =
          PromotionStatus.fromCode(stringValue(latest, PromotionDdbSchema.FIELD_STATUS));
      if (latestStatus == targetStatus) {
        return;
      }
      throw new PromotionCustomException(PromotionExceptionCode.INVALID_ARGUMENT);
    }
  }

  private void updateOutboxStatusRequired(
      String outboxId,
      String updateExpression,
      Map<String, String> names,
      Map<String, AttributeValue> values) {
    try {
      dynamoDbClient.updateItem(UpdateItemRequest.builder()
          .tableName(outboxTable)
          .key(outboxKey(outboxId))
          .updateExpression(updateExpression)
          .conditionExpression("attribute_exists(" + PromotionOutboxDdbExpressions.NAME_ID + ")")
          .expressionAttributeNames(mergeNames(PromotionOutboxDdbExpressions.namesForId(), names))
          .expressionAttributeValues(values)
          .build());
    } catch (ConditionalCheckFailedException e) {
      throw new PromotionCustomException(PromotionExceptionCode.INVALID_ARGUMENT);
    }
  }

  private software.amazon.awssdk.services.dynamodb.model.Update buildPromotionStatusUpdate(
      String promotionId, PromotionStatus fromStatus, PromotionStatus targetStatus, Instant now) {
    return software.amazon.awssdk.services.dynamodb.model.Update.builder()
        .tableName(promotionTable)
        .key(Map.of(PromotionDdbSchema.FIELD_ID, s(promotionId)))
        .updateExpression("SET "
            + PromotionDdbExpressions.NAME_PREVIOUS_STATUS + " = "
            + PromotionDdbExpressions.NAME_STATUS + ", "
            + PromotionDdbExpressions.NAME_STATUS + " = "
            + PromotionDdbExpressions.VALUE_STATUS + ", "
            + PromotionDdbExpressions.NAME_UPDATED_AT + " = "
            + PromotionDdbExpressions.VALUE_UPDATED_AT)
        .conditionExpression(
            "attribute_exists(" + PromotionDdbExpressions.NAME_ID + ") AND "
                + PromotionDdbExpressions.NAME_STATUS + " = "
                + PromotionDdbExpressions.VALUE_EXPECTED_STATUS)
        .expressionAttributeNames(Map.of(
            PromotionDdbExpressions.NAME_ID, PromotionDdbSchema.FIELD_ID,
            PromotionDdbExpressions.NAME_STATUS, PromotionDdbSchema.FIELD_STATUS,
            PromotionDdbExpressions.NAME_PREVIOUS_STATUS, PromotionDdbSchema.FIELD_PREVIOUS_STATUS,
            PromotionDdbExpressions.NAME_UPDATED_AT, PromotionDdbSchema.FIELD_UPDATED_AT))
        .expressionAttributeValues(Map.of(
            PromotionDdbExpressions.VALUE_EXPECTED_STATUS, s(fromStatus.getCode()),
            PromotionDdbExpressions.VALUE_STATUS, s(targetStatus.getCode()),
            PromotionDdbExpressions.VALUE_UPDATED_AT, n(now.toEpochMilli())))
        .build();
  }

  private software.amazon.awssdk.services.dynamodb.model.Update
      buildPromotionSummaryStatusTransitionUpdate(
          String userSub, PromotionStatus fromStatus, PromotionStatus targetStatus, Instant now) {
    String fromStatusCountName = statusCountAttributeName(fromStatus);
    String toStatusCountName = statusCountAttributeName(targetStatus);

    return software.amazon.awssdk.services.dynamodb.model.Update.builder()
        .tableName(promotionTable)
        .key(Map.of(PromotionDdbSchema.FIELD_ID, s(PromotionSummary.idOf(userSub))))
        .updateExpression(updatePromotionSummaryStatusTransition(
            fromStatusCountName != null,
            toStatusCountName != null))
        .expressionAttributeNames(namesForPromotionSummaryStatusTransition(
            fromStatusCountName,
            toStatusCountName))
        .expressionAttributeValues(Map.of(
            PromotionDdbExpressions.VALUE_UPDATED_AT, n(now.toEpochMilli()),
            PromotionDdbExpressions.VALUE_ZERO, n(0L),
            PromotionDdbExpressions.VALUE_ONE, n(1L)))
        .build();
  }

  private Map<String, AttributeValue> findPromotionItem(String promotionId) {
    Map<String, AttributeValue> item = dynamoDbClient.getItem(GetItemRequest.builder()
        .tableName(promotionTable)
        .key(Map.of(PromotionDdbSchema.FIELD_ID, s(promotionId)))
        .consistentRead(true)
        .build()).item();
    if (item == null || item.isEmpty()) {
      throw new PromotionCustomException(PromotionExceptionCode.NOT_FOUND);
    }
    return item;
  }

  private static String updatePromotionSummaryStatusTransition(
      boolean hasFromStatus,
      boolean hasToStatus) {
    String expression = "SET " + PromotionDdbExpressions.NAME_UPDATED_AT + " = "
        + PromotionDdbExpressions.VALUE_UPDATED_AT;
    if (hasFromStatus) {
      expression += ", #fromStatusCount = if_not_exists(#fromStatusCount, "
          + PromotionDdbExpressions.VALUE_ZERO + ") - " + PromotionDdbExpressions.VALUE_ONE;
    }
    if (hasToStatus) {
      expression += ", #toStatusCount = if_not_exists(#toStatusCount, "
          + PromotionDdbExpressions.VALUE_ZERO + ") + " + PromotionDdbExpressions.VALUE_ONE;
    }
    return expression;
  }

  private static Map<String, String> namesForPromotionSummaryStatusTransition(
      String fromStatusCountName, String toStatusCountName) {
    Map<String, String> names = new LinkedHashMap<>();
    names.put(PromotionDdbExpressions.NAME_UPDATED_AT, PromotionDdbSchema.FIELD_UPDATED_AT);
    if (fromStatusCountName != null) {
      names.put("#fromStatusCount", fromStatusCountName);
    }
    if (toStatusCountName != null) {
      names.put("#toStatusCount", toStatusCountName);
    }
    return names;
  }

  private static String statusCountAttributeName(PromotionStatus status) {
    if (status == null) {
      return null;
    }
    return switch (status) {
      case PAYMENT_PENDING, PAYMENT_COMPLETE -> PromotionDdbSchema.FIELD_PAYMENT_PENDING_COUNT;
      case DRAFT_SUBMITTED -> PromotionDdbSchema.FIELD_DRAFT_SUBMITTED_COUNT;
      case FINALS_PENDING, FINALS_REQUESTER_PENDING, REQUESTER_APPROVED, FINALS_REQUESTER_REJECTED,
          FINALS_ADMIN_REJECTED, IMAGE_SUBMITTED -> null;
      case COMING_SOON -> PromotionDdbSchema.FIELD_COMING_SOON_COUNT;
      case ACTIVE -> PromotionDdbSchema.FIELD_ACTIVE_COUNT;
      case CANCELLED -> null;
      case ENDED -> PromotionDdbSchema.FIELD_ENDED_COUNT;
      case DRAFT_REJECTED -> PromotionDdbSchema.FIELD_DRAFT_REJECTED_COUNT;
      case DELETED -> PromotionDdbSchema.FIELD_DELETED_COUNT;
    };
  }

  private static Map<String, String> mergeNames(
      Map<String, String> left, Map<String, String> right) {
    Map<String, String> merged = new HashMap<>(left);
    merged.putAll(right);
    return merged;
  }

  private static Map<String, AttributeValue> outboxKey(String outboxId) {
    return Map.of(PromotionOutboxDdbSchema.FIELD_ID, s(outboxId));
  }

  private static String stringValue(Map<String, AttributeValue> item, String fieldName) {
    AttributeValue value = item.get(fieldName);
    if (value == null || value.s() == null || value.s().isBlank()) {
      return null;
    }
    return value.s();
  }

  private static AttributeValue s(String value) {
    return AttributeValue.fromS(value);
  }

  private static AttributeValue n(long value) {
    return AttributeValue.fromN(Long.toString(value));
  }
}
