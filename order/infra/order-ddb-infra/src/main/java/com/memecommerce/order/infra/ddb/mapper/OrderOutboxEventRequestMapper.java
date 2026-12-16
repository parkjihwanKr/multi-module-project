package com.memecommerce.order.infra.ddb.mapper;

import com.memecommerce.order.infra.ddb.constants.OrderOutboxDdbExpressions;
import com.memecommerce.order.infra.ddb.constants.OrderOutboxDdbTokens;
import com.memecommerce.order.infra.ddb.schema.OrderDdbSchema;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;

public final class OrderOutboxEventRequestMapper {
  private OrderOutboxEventRequestMapper() {}

  public static UpdateItemRequest buildOutboxPublishedUpdate(
      String orderOutboxTable, String outboxId, Instant now) {
    return outboxStatusUpdate(
        orderOutboxTable,
        outboxId,
        OrderOutboxDdbExpressions.UPDATE_SET_OUTBOX_PUBLISHED,
        OrderOutboxDdbExpressions.CONDITION_OUTBOX_PENDING,
        Map.of(
            OrderOutboxDdbTokens.VALUE_PENDING, s(OrderDdbSchema.OUTBOX_STATUS_PENDING),
            OrderOutboxDdbTokens.VALUE_PUBLISHED, s(OrderDdbSchema.OUTBOX_STATUS_PUBLISHED),
            OrderOutboxDdbTokens.VALUE_NOW, n(now.toEpochMilli())));
  }

  public static UpdateItemRequest buildOutboxProcessingUpdate(
      String orderOutboxTable, String outboxId, Instant now) {
    return outboxStatusUpdate(
        orderOutboxTable,
        outboxId,
        OrderOutboxDdbExpressions.UPDATE_SET_OUTBOX_PROCESSING,
        OrderOutboxDdbExpressions.CONDITION_OUTBOX_PENDING,
        Map.of(
            OrderOutboxDdbTokens.VALUE_PENDING, s(OrderDdbSchema.OUTBOX_STATUS_PENDING),
            OrderOutboxDdbTokens.VALUE_PROCESSING, s(OrderDdbSchema.OUTBOX_STATUS_PROCESSING),
            OrderOutboxDdbTokens.VALUE_NOW, n(now.toEpochMilli())));
  }

  public static UpdateItemRequest buildOutboxDoneUpdate(
      String orderOutboxTable, String outboxId, Instant now) {
    return outboxStatusUpdate(
        orderOutboxTable,
        outboxId,
        OrderOutboxDdbExpressions.UPDATE_SET_OUTBOX_DONE,
        OrderOutboxDdbExpressions.CONDITION_OUTBOX_DONE_ALLOWED,
        Map.of(
            OrderOutboxDdbTokens.VALUE_PENDING, s(OrderDdbSchema.OUTBOX_STATUS_PENDING),
            OrderOutboxDdbTokens.VALUE_PUBLISHED, s(OrderDdbSchema.OUTBOX_STATUS_PUBLISHED),
            OrderOutboxDdbTokens.VALUE_PROCESSING, s(OrderDdbSchema.OUTBOX_STATUS_PROCESSING),
            OrderOutboxDdbTokens.VALUE_DONE, s(OrderDdbSchema.OUTBOX_STATUS_DONE),
            OrderOutboxDdbTokens.VALUE_NOW, n(now.toEpochMilli())));
  }

  public static UpdateItemRequest buildOutboxFailedUpdate(
      String orderOutboxTable, String outboxId, String lastError, Instant now) {
    return outboxStatusUpdate(
        orderOutboxTable,
        outboxId,
        OrderOutboxDdbExpressions.UPDATE_SET_OUTBOX_FAILED,
        OrderOutboxDdbExpressions.CONDITION_ATTRIBUTE_EXISTS_ID_NAME,
        Map.of(
            OrderOutboxDdbTokens.VALUE_FAILED, s(OrderDdbSchema.OUTBOX_STATUS_FAILED),
            OrderOutboxDdbTokens.VALUE_ERROR,
                s(lastError == null ? OrderDdbSchema.EMPTY : lastError),
            OrderOutboxDdbTokens.VALUE_NOW, n(now.toEpochMilli())));
  }

  public static UpdateItemRequest buildTryOutboxProcessingUpdate(
      String orderOutboxTable, String outboxId, Instant now) {
    return outboxStatusUpdate(
        orderOutboxTable,
        outboxId,
        OrderOutboxDdbExpressions.UPDATE_SET_OUTBOX_PROCESSING,
        OrderOutboxDdbExpressions.CONDITION_OUTBOX_RETRY_PROCESSING_ALLOWED,
        Map.of(
            OrderOutboxDdbTokens.VALUE_PENDING, s(OrderDdbSchema.OUTBOX_STATUS_PENDING),
            OrderOutboxDdbTokens.VALUE_PUBLISHED, s(OrderDdbSchema.OUTBOX_STATUS_PUBLISHED),
            OrderOutboxDdbTokens.VALUE_FAILED, s(OrderDdbSchema.OUTBOX_STATUS_FAILED),
            OrderOutboxDdbTokens.VALUE_PROCESSING, s(OrderDdbSchema.OUTBOX_STATUS_PROCESSING),
            OrderOutboxDdbTokens.VALUE_NOW, n(now.toEpochMilli())));
  }

  private static UpdateItemRequest outboxStatusUpdate(
      String orderOutboxTable,
      String outboxId,
      String updateExpression,
      String conditionExpression,
      Map<String, AttributeValue> values) {
    Map<String, String> names = expressionAttributeNames(updateExpression, conditionExpression);
    return UpdateItemRequest.builder()
        .tableName(orderOutboxTable)
        .key(Map.of(OrderDdbSchema.OUTBOX_FIELD_ID, s(outboxId)))
        .updateExpression(updateExpression)
        .conditionExpression(conditionExpression)
        .expressionAttributeNames(names)
        .expressionAttributeValues(valuesUsedBy(updateExpression, conditionExpression, values))
        .build();
  }

  private static Map<String, AttributeValue> valuesUsedBy(
      String updateExpression, String conditionExpression, Map<String, AttributeValue> values) {
    String expression = updateExpression + " " + conditionExpression;
    Map<String, AttributeValue> used = new HashMap<>();
    for (Map.Entry<String, AttributeValue> entry : values.entrySet()) {
      if (containsExpressionToken(expression, entry.getKey())) {
        used.put(entry.getKey(), entry.getValue());
      }
    }
    return Map.copyOf(used);
  }

  private static boolean containsExpressionToken(String expression, String token) {
    int fromIndex = 0;
    while (fromIndex >= 0) {
      int index = expression.indexOf(token, fromIndex);
      if (index < 0) return false;

      int endIndex = index + token.length();
      if (endIndex == expression.length()
          || !isExpressionTokenCharacter(expression.charAt(endIndex))) {
        return true;
      }
      fromIndex = endIndex;
    }
    return false;
  }

  private static boolean isExpressionTokenCharacter(char value) {
    return Character.isLetterOrDigit(value) || value == '_';
  }

  private static Map<String, String> expressionAttributeNames(
      String updateExpression, String conditionExpression) {
    HashMap<String, String> names = new HashMap<>();
    String expression = updateExpression + " " + conditionExpression;

    if (expression.contains(OrderOutboxDdbTokens.NAME_ID)) {
      names.put(OrderOutboxDdbTokens.NAME_ID, OrderDdbSchema.OUTBOX_FIELD_ID);
    }
    if (expression.contains(OrderOutboxDdbTokens.NAME_ST)) {
      names.put(OrderOutboxDdbTokens.NAME_ST, OrderDdbSchema.OUTBOX_FIELD_STATUS);
    }
    if (expression.contains(OrderOutboxDdbTokens.NAME_UPDATED_AT)) {
      names.put(OrderOutboxDdbTokens.NAME_UPDATED_AT, OrderDdbSchema.OUTBOX_FIELD_UPDATED_AT);
    }
    if (expression.contains(OrderOutboxDdbTokens.NAME_LAST_ERROR)) {
      names.put(OrderOutboxDdbTokens.NAME_LAST_ERROR, OrderDdbSchema.OUTBOX_FIELD_LAST_ERROR);
    }
    return Map.copyOf(names);
  }

  private static AttributeValue s(String value) {
    return AttributeValue.builder().s(value).build();
  }

  private static AttributeValue n(long value) {
    return AttributeValue.builder().n(Long.toString(value)).build();
  }
}
