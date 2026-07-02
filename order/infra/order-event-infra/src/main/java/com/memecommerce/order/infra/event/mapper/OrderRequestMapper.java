package com.memecommerce.order.infra.event.mapper;

import com.memecommerce.order.domain.entity.OrderHistorySummary;
import com.memecommerce.order.domain.entity.OrderProductDailySummary;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.entity.OrderSummary;
import com.memecommerce.order.infra.ddb.constants.OrderDdbExpressions;
import com.memecommerce.order.infra.ddb.constants.OrderDdbTokens;
import com.memecommerce.order.infra.ddb.schema.OrderDdbSchema;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ReturnValuesOnConditionCheckFailure;
import software.amazon.awssdk.services.dynamodb.model.Update;

public class OrderRequestMapper {
  private static final ZoneId AGGREGATION_ZONE = ZoneId.of("Asia/Seoul");
  private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ISO_LOCAL_DATE;

  public static Update buildMarkStatusIfAwaitingPaymentUpdate(
      String orderTable, String orderId, OrderStatus targetStatus, Instant now) {
    return Update.builder()
        .tableName(orderTable)
        .key(Map.of(OrderDdbSchema.FIELD_ID, s(orderId)))
        .updateExpression(updateSetStatusIfAwaitingPayment())
        .conditionExpression(OrderDdbExpressions.CONDITION_MARK_PAID_IF_AWAITING_PAYMENT)
        .expressionAttributeNames(withVersionName(Map.of(
            OrderDdbTokens.NAME_STATUS, OrderDdbSchema.FIELD_STATUS,
            OrderDdbTokens.NAME_PAID_AT, OrderDdbSchema.FIELD_PAID_AT,
            OrderDdbTokens.NAME_UPDATED_AT, OrderDdbSchema.FIELD_UPDATED_AT)))
        .expressionAttributeValues(withVersionValues(Map.of(
            OrderDdbTokens.VALUE_STATUS, s(targetStatus.getCode()),
            OrderDdbTokens.VALUE_PREPARE, s(OrderStatus.PREPARE.getCode()),
            OrderDdbTokens.VALUE_PAYMENT_PENDING, s(OrderStatus.PAYMENT_PENDING.getCode()),
            OrderDdbTokens.VALUE_PAID_AT, n(now.toEpochMilli()),
            OrderDdbTokens.VALUE_UPDATED_AT, n(now.toEpochMilli()))))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();
  }

  public static Update buildMarkOrderHistorySummaryStatusUpdate(
      String orderTable, String orderId, OrderStatus targetStatus, Instant now) {
    return Update.builder()
        .tableName(orderTable)
        .key(Map.of(OrderDdbSchema.FIELD_ID, s(historySummaryId(orderId))))
        .updateExpression("SET "
            + OrderDdbTokens.NAME_STATUS + " = " + OrderDdbTokens.VALUE_STATUS
            + ", " + OrderDdbTokens.NAME_PAID_AT + " = " + OrderDdbTokens.VALUE_PAID_AT
            + ", " + OrderDdbTokens.NAME_UPDATED_AT + " = " + OrderDdbTokens.VALUE_UPDATED_AT)
        .conditionExpression(OrderDdbExpressions.CONDITION_ATTRIBUTE_EXISTS_ID_NAME)
        .expressionAttributeNames(Map.of(
            OrderDdbTokens.NAME_ID, OrderDdbSchema.FIELD_ID,
            OrderDdbTokens.NAME_STATUS, OrderDdbSchema.FIELD_STATUS,
            OrderDdbTokens.NAME_PAID_AT, OrderDdbSchema.FIELD_PAID_AT,
            OrderDdbTokens.NAME_UPDATED_AT, OrderDdbSchema.FIELD_UPDATED_AT))
        .expressionAttributeValues(Map.of(
            OrderDdbTokens.VALUE_STATUS, s(targetStatus.getCode()),
            OrderDdbTokens.VALUE_PAID_AT, n(now.toEpochMilli()),
            OrderDdbTokens.VALUE_UPDATED_AT, n(now.toEpochMilli())))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();
  }

  public static Update buildOrderSummaryStatusTransitionUpdate(
      String orderTable,
      String orderedSub,
      OrderStatus fromStatus,
      OrderStatus toStatus,
      Instant now) {
    if (fromStatus == toStatus) {
      return buildTouchOrderSummaryUpdate(orderTable, orderedSub, now);
    }

    String fromStatusCountName = statusCountAttributeName(fromStatus);
    String toStatusCountName = statusCountAttributeName(toStatus);

    Map<String, AttributeValue> values = new HashMap<>();
    values.put(OrderDdbTokens.VALUE_NOW, n(now.toEpochMilli()));
    values.put(OrderDdbTokens.VALUE_INITIAL_VER, n(0L));
    values.put(OrderDdbTokens.VALUE_VER_INCREMENT, n(1L));

    return Update.builder()
        .tableName(orderTable)
        .key(Map.of(OrderDdbSchema.FIELD_ID, s(OrderSummary.idOf(orderedSub))))
        .updateExpression(updateOrderSummaryStatusTransition(
            fromStatusCountName != null,
            toStatusCountName != null))
        .expressionAttributeNames(namesForOrderSummaryStatusTransition(
            fromStatusCountName,
            toStatusCountName))
        .expressionAttributeValues(values)
        .build();
  }

  public static Update buildTouchOrderSummaryUpdate(
      String orderTable, String orderedSub, Instant now) {
    return Update.builder()
        .tableName(orderTable)
        .key(Map.of(OrderDdbSchema.FIELD_ID, s(OrderSummary.idOf(orderedSub))))
        .updateExpression("SET " + OrderDdbTokens.NAME_UPDATED_AT + " = "
            + OrderDdbTokens.VALUE_NOW)
        .expressionAttributeNames(Map.of(
            OrderDdbTokens.NAME_UPDATED_AT, OrderDdbSchema.FIELD_UPDATED_AT))
        .expressionAttributeValues(Map.of(
            OrderDdbTokens.VALUE_NOW, n(now.toEpochMilli())))
        .build();
  }

  public static Update buildProductDailyPaidSummaryUpdate(
      String orderTable, String productId, Instant paidAt, Instant now) {
    String aggregationDate = aggregationDate(paidAt);
    Map<String, AttributeValue> values = new HashMap<>();
    values.put(OrderDdbTokens.VALUE_TARGET_ID, s(productId));
    values.put(OrderDdbTokens.VALUE_STATUS, s(aggregationDate));
    values.put(OrderDdbTokens.VALUE_NOW, n(now.toEpochMilli()));
    values.put(OrderDdbTokens.VALUE_INITIAL_VER, n(0L));
    values.put(OrderDdbTokens.VALUE_VER_INCREMENT, n(1L));

    return Update.builder()
        .tableName(orderTable)
        .key(Map.of(
            OrderDdbSchema.FIELD_ID,
            s(OrderProductDailySummary.idOf(productId, aggregationDate))))
        .updateExpression("SET "
            + OrderDdbTokens.NAME_TARGET_ID + " = if_not_exists("
            + OrderDdbTokens.NAME_TARGET_ID + ", " + OrderDdbTokens.VALUE_TARGET_ID + "), "
            + OrderDdbTokens.NAME_STATUS + " = if_not_exists("
            + OrderDdbTokens.NAME_STATUS + ", " + OrderDdbTokens.VALUE_STATUS + "), "
            + OrderDdbTokens.NAME_CREATED_AT + " = if_not_exists("
            + OrderDdbTokens.NAME_CREATED_AT + ", " + OrderDdbTokens.VALUE_NOW + "), "
            + OrderDdbTokens.NAME_UPDATED_AT + " = " + OrderDdbTokens.VALUE_NOW
            + " ADD " + OrderDdbTokens.NAME_QUANTITY + " " + OrderDdbTokens.VALUE_VER_INCREMENT)
        .expressionAttributeNames(Map.of(
            OrderDdbTokens.NAME_TARGET_ID, OrderDdbSchema.FIELD_TARGET_ID,
            OrderDdbTokens.NAME_STATUS, OrderDdbSchema.FIELD_AGGREGATION_DATE,
            OrderDdbTokens.NAME_QUANTITY, OrderDdbSchema.FIELD_PAID_COUNT,
            OrderDdbTokens.NAME_CREATED_AT, OrderDdbSchema.FIELD_CREATED_AT,
            OrderDdbTokens.NAME_UPDATED_AT, OrderDdbSchema.FIELD_UPDATED_AT))
        .expressionAttributeValues(values)
        .build();
  }

  private static Map<String, String> namesForOrderSummaryStatusTransition(
      String fromStatusCountName,
      String toStatusCountName) {
    Map<String, String> names = new LinkedHashMap<>();
    names.put(OrderDdbTokens.NAME_UPDATED_AT, OrderDdbSchema.FIELD_UPDATED_AT);
    if (fromStatusCountName != null) {
      names.put(OrderDdbTokens.NAME_FIELD_PREFIX + "From", fromStatusCountName);
    }
    if (toStatusCountName != null) {
      names.put(OrderDdbTokens.NAME_FIELD_PREFIX + "To", toStatusCountName);
    }
    return names;
  }

  private static String updateSetStatusIfAwaitingPayment() {
    return "SET " + OrderDdbTokens.NAME_STATUS + " = " + OrderDdbTokens.VALUE_STATUS
        + ", " + OrderDdbTokens.NAME_PAID_AT + " = " + OrderDdbTokens.VALUE_PAID_AT
        + ", " + OrderDdbTokens.NAME_UPDATED_AT + " = " + OrderDdbTokens.VALUE_UPDATED_AT
        + ", " + OrderDdbExpressions.UPDATE_VER_INCREMENT;
  }

  private static Map<String, String> withVersionName(Map<String, String> names) {
    Map<String, String> copy = new HashMap<>(names);
    copy.put(OrderDdbTokens.NAME_VER, OrderDdbSchema.FIELD_VER);
    return copy;
  }

  private static Map<String, AttributeValue> withVersionValues(
      Map<String, AttributeValue> values) {
    Map<String, AttributeValue> copy = new HashMap<>(values);
    copy.put(OrderDdbTokens.VALUE_INITIAL_VER, n(0L));
    copy.put(OrderDdbTokens.VALUE_VER_INCREMENT, n(1L));
    return copy;
  }

  private static String historySummaryId(String orderId) {
    return OrderHistorySummary.ID_PREFIX + orderId;
  }

  private static String updateOrderSummaryStatusTransition(
      boolean hasFromStatus,
      boolean hasToStatus) {
    String expression = "SET " + OrderDdbTokens.NAME_UPDATED_AT + " = "
        + OrderDdbTokens.VALUE_NOW;
    if (hasFromStatus) {
      expression += ", " + OrderDdbTokens.NAME_FIELD_PREFIX + "From"
          + " = if_not_exists(" + OrderDdbTokens.NAME_FIELD_PREFIX + "From"
          + ", " + OrderDdbTokens.VALUE_INITIAL_VER + ") - "
          + OrderDdbTokens.VALUE_VER_INCREMENT;
    }
    if (hasToStatus) {
      expression += ", " + OrderDdbTokens.NAME_FIELD_PREFIX + "To"
          + " = if_not_exists(" + OrderDdbTokens.NAME_FIELD_PREFIX + "To"
          + ", " + OrderDdbTokens.VALUE_INITIAL_VER + ") + "
          + OrderDdbTokens.VALUE_VER_INCREMENT;
    }
    return expression;
  }

  private static String statusCountAttributeName(OrderStatus status) {
    if (status == null) {
      return null;
    }
    return switch (status) {
      case PREPARE -> OrderDdbSchema.FIELD_PREPARE_COUNT;
      case PAYMENT_PENDING -> OrderDdbSchema.FIELD_PAYMENT_PENDING_COUNT;
      case PAID -> OrderDdbSchema.FIELD_PAID_COUNT;
      case SHIPPING -> OrderDdbSchema.FIELD_SHIPPING_COUNT;
      case COMPLETED -> OrderDdbSchema.FIELD_COMPLETED_COUNT;
      case CONFIRMED -> OrderDdbSchema.FIELD_CONFIRMED_COUNT;
      case REJECTED -> OrderDdbSchema.FIELD_REJECTED_COUNT;
      case REFUNDING -> OrderDdbSchema.FIELD_REFUNDING_COUNT;
      case CANCELLED -> OrderDdbSchema.FIELD_CANCELLED_COUNT;
      case REFUNDED -> OrderDdbSchema.FIELD_REFUNDED_COUNT;
    };
  }

  private static String aggregationDate(Instant paidAt) {
    return DATE_FORMATTER.format(paidAt.atZone(AGGREGATION_ZONE).toLocalDate());
  }

  private static AttributeValue s(String value) {
    return AttributeValue.fromS(value);
  }

  private static AttributeValue n(long value) {
    return AttributeValue.fromN(Long.toString(value));
  }
}
