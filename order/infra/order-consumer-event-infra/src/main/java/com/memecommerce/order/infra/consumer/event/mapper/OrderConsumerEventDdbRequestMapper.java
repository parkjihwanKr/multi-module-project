package com.memecommerce.order.infra.consumer.event.mapper;

import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderHistorySummary;
import com.memecommerce.order.domain.entity.OrderProductDailySummary;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.entity.OrderSummary;
import com.memecommerce.order.domain.entity.OrderType;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.infra.ddb.constants.OrderDdbExpressions;
import com.memecommerce.order.infra.ddb.constants.OrderDdbTokens;
import com.memecommerce.order.infra.ddb.schema.OrderDdbSchema;
import com.memecommerce.order.infra.ddb.supoort.OrderDdbAdapterSupport;
import com.memecommerce.order.port.consumer.event.usecase.result.ConsumeOrderOutboxMessageResult;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.Put;
import software.amazon.awssdk.services.dynamodb.model.ReturnValuesOnConditionCheckFailure;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItem;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsRequest;
import software.amazon.awssdk.services.dynamodb.model.Update;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;

/** DynamoDB 요청 구성 전용. IO와 업무 정책을 수행하지 않는다. */
public final class OrderConsumerEventDdbRequestMapper {
  private OrderConsumerEventDdbRequestMapper() {}

  public static Put buildPaymentPendingOrderPut(
      ConsumeOrderOutboxMessageResult messageResult,
      Instant now,
      String configuredOrderTable) {
    Map<String, AttributeValue> item = new HashMap<>();
    item.put(OrderDdbSchema.FIELD_ID, s(requireNonBlank(OrderDdbSchema.FIELD_ORDER_ID, messageResult.getOrderId())));
    item.put(OrderDdbSchema.FIELD_ORDER_TYPE, s(orderType(messageResult).getCode()));
    item.put(
        OrderDdbSchema.FIELD_IDEMPOTENCY_KEY,
        s(requireNonBlank(OrderDdbSchema.FIELD_IDEMPOTENCY_KEY, messageResult.getIdempotencyKey())));
    item.put(OrderDdbSchema.FIELD_STATUS, s(OrderStatus.PAYMENT_PENDING.getCode()));
    item.put(
        OrderDdbSchema.FIELD_TARGET_ID,
        s(requireNonBlank(OrderDdbSchema.FIELD_TARGET_ID, messageResult.getTargetId())));
    item.put(
        OrderDdbSchema.FIELD_ORDERED_SUB,
        s(requireNonBlank(OrderDdbSchema.FIELD_ORDERED_SUB, messageResult.getOrderedSub())));
    putStringIfNotBlank(item, OrderDdbSchema.FIELD_ITEM_NAME, messageResult.getItemName());
    putStringIfNotBlank(item, OrderDdbSchema.FIELD_ITEM_COVER_IMAGE_KEY, messageResult.getItemCoverImageKey());
    item.put(OrderDdbSchema.FIELD_QUANTITY, n(quantity(messageResult)));
    item.put(OrderDdbSchema.FIELD_PRICE, n(amount(messageResult)));
    item.put(OrderDdbSchema.FIELD_TOTAL_PRICE, n(amount(messageResult)));
    item.put(OrderDdbSchema.FIELD_CREATED_AT, n(now.toEpochMilli()));
    item.put(OrderDdbSchema.FIELD_UPDATED_AT, n(now.toEpochMilli()));
    item.put(OrderDdbSchema.FIELD_VER, n(0L));
    item.put(OrderDdbSchema.FIELD_IS_DELETED, AttributeValue.fromBool(false));

    return Put.builder()
        .tableName(configuredOrderTable)
        .item(item)
        .conditionExpression(OrderDdbExpressions.CONDITION_ATTRIBUTE_NOT_EXISTS_PK)
        .expressionAttributeNames(Map.of(OrderDdbTokens.NAME_PK, OrderDdbSchema.FIELD_ID))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();
  }

  public static AttributeValue s(String value) {
    return AttributeValue.fromS(value);
  }

  public static String requireNonBlank(String fieldName, String value) {
    if (value == null || value.isBlank()) {
      throw OrderCustomException.invalidArgument(fieldName + " must not be blank");
    }
    return value;
  }

  public static OrderType orderType(ConsumeOrderOutboxMessageResult messageResult) {
    return OrderType.findByCodeOrName(messageResult.getOrderType())
        .or(() -> OrderType.findByCodeOrName(messageResult.getTargetType()))
        .orElse(OrderType.PROMOTION_REGISTRATION);
  }

  public static void putStringIfNotBlank(
      Map<String, AttributeValue> item,
      String fieldName,
      String value) {
    if (value != null && !value.isBlank()) {
      item.put(fieldName, s(value));
    }
  }

  public static AttributeValue n(long value) {
    return AttributeValue.fromN(Long.toString(value));
  }

  public static long quantity(ConsumeOrderOutboxMessageResult messageResult) {
    Long quantity = messageResult.getReservedQty();
    if (quantity == null || quantity <= 0L) {
      throw OrderCustomException.invalidArgument("quantity must be positive");
    }
    return quantity;
  }

  public static AttributeValue n(BigDecimal value) {
    return AttributeValue.fromN(value.toPlainString());
  }

  public static BigDecimal amount(ConsumeOrderOutboxMessageResult messageResult) {
    Long amount = messageResult.getAmount();
    if (amount == null || amount <= 0L) {
      throw OrderCustomException.invalidArgument("amount must be positive");
    }
    return BigDecimal.valueOf(amount);
  }

  public static Put buildPaymentPendingOrderHistorySummaryPut(
      ConsumeOrderOutboxMessageResult messageResult,
      Instant now,
      String configuredOrderTable) {
    Map<String, AttributeValue> item = new HashMap<>();
    item.put(
        OrderDdbSchema.FIELD_ID, s(OrderHistorySummary.ID_PREFIX + messageResult.getOrderId()));
    item.put(OrderDdbSchema.FIELD_ORDERED_SUB, s(messageResult.getOrderedSub()));
    item.put(OrderDdbSchema.FIELD_ORDER_TYPE, s(orderType(messageResult).getCode()));
    item.put(OrderDdbSchema.FIELD_TARGET_ID, s(messageResult.getTargetId()));
    putStringIfNotBlank(item, OrderDdbSchema.FIELD_ITEM_NAME, messageResult.getItemName());
    putStringIfNotBlank(item, OrderDdbSchema.FIELD_ITEM_COVER_IMAGE_KEY, messageResult.getItemCoverImageKey());
    item.put(OrderDdbSchema.FIELD_STATUS, s(OrderStatus.PAYMENT_PENDING.getCode()));
    item.put(OrderDdbSchema.FIELD_TOTAL_PRICE, n(amount(messageResult)));
    item.put(OrderDdbSchema.FIELD_QUANTITY, n(quantity(messageResult)));
    item.put(OrderDdbSchema.FIELD_CREATED_AT, n(now.toEpochMilli()));
    item.put(OrderDdbSchema.FIELD_UPDATED_AT, n(now.toEpochMilli()));

    return Put.builder()
        .tableName(configuredOrderTable)
        .item(item)
        .conditionExpression(OrderDdbExpressions.CONDITION_ATTRIBUTE_NOT_EXISTS_PK)
        .expressionAttributeNames(Map.of(OrderDdbTokens.NAME_PK, OrderDdbSchema.FIELD_ID))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();
  }

  public static Update buildCreateOrderSummaryUpdate(
      ConsumeOrderOutboxMessageResult messageResult,
      Instant now,
      String configuredOrderTable) {
    Map<String, AttributeValue> values = new HashMap<>();
    values.put(OrderDdbTokens.VALUE_SUB, s(messageResult.getOrderedSub()));
    values.put(OrderDdbTokens.VALUE_NOW, n(now.toEpochMilli()));
    values.put(OrderDdbTokens.VALUE_INITIAL_VER, n(0L));
    values.put(OrderDdbTokens.VALUE_VER_INCREMENT, n(1L));

    return Update.builder()
        .tableName(configuredOrderTable)
        .key(Map.of(OrderDdbSchema.FIELD_ID, s(OrderSummary.idOf(messageResult.getOrderedSub()))))
        .updateExpression(updateCreateOrderSummary())
        .expressionAttributeNames(namesForCreateOrderSummary())
        .expressionAttributeValues(values)
        .build();
  }

  public static String updateCreateOrderSummary() {
    return OrderDdbExpressions.UPDATE_SET_PREFIX
        + OrderDdbTokens.NAME_SUB
        + OrderDdbExpressions.CONDITION_UPDATE_CREATE_ORDER_SUMMARY
        + OrderDdbTokens.NAME_SUB
        + ", "
        + OrderDdbTokens.VALUE_SUB
        + "), "
        + OrderDdbTokens.NAME_UPDATED_AT
        + OrderDdbExpressions.OP_EQUALS
        + OrderDdbTokens.VALUE_NOW
        + ", "
        + OrderDdbTokens.NAME_CREATED_AT
        + OrderDdbExpressions.CONDITION_UPDATE_CREATE_ORDER_SUMMARY
        + OrderDdbTokens.NAME_CREATED_AT
        + ", "
        + OrderDdbTokens.VALUE_NOW
        + "), "
        + OrderDdbTokens.NAME_FIELD_PREFIX
        + OrderDdbSchema.FIELD_TOTAL
        + OrderDdbExpressions.CONDITION_UPDATE_CREATE_ORDER_SUMMARY
        + OrderDdbTokens.NAME_FIELD_PREFIX
        + OrderDdbSchema.FIELD_TOTAL
        + ", "
        + OrderDdbTokens.VALUE_INITIAL_VER
        + ") + "
        + OrderDdbTokens.VALUE_VER_INCREMENT
        + ", "
        + OrderDdbTokens.NAME_FIELD_PREFIX
        + OrderDdbSchema.FIELD_PAYMENT_PENDING
        + OrderDdbExpressions.CONDITION_UPDATE_CREATE_ORDER_SUMMARY
        + OrderDdbTokens.NAME_FIELD_PREFIX
        + OrderDdbSchema.FIELD_PAYMENT_PENDING
        + ", "
        + OrderDdbTokens.VALUE_INITIAL_VER
        + ") + "
        + OrderDdbTokens.VALUE_VER_INCREMENT;
  }

  public static Map<String, String> namesForCreateOrderSummary() {
    Map<String, String> names = new LinkedHashMap<>();
    names.put(OrderDdbTokens.NAME_SUB, OrderDdbSchema.FIELD_USER_SUB);
    names.put(OrderDdbTokens.NAME_CREATED_AT, OrderDdbSchema.FIELD_CREATED_AT);
    names.put(OrderDdbTokens.NAME_UPDATED_AT, OrderDdbSchema.FIELD_UPDATED_AT);
    names.put(OrderDdbTokens.NAME_FIELD_PREFIX + OrderDdbSchema.FIELD_TOTAL, OrderDdbSchema.FIELD_TOTAL_COUNT);
    names.put(
        OrderDdbTokens.NAME_FIELD_PREFIX + OrderDdbSchema.FIELD_PAYMENT_PENDING,
        OrderDdbSchema.FIELD_PAYMENT_PENDING_COUNT);
    return names;
  }

  public static TransactWriteItem buildMarkStatusIfAwaitingPaymentTransactWriteItem(
      String configuredOrderTable,
      String orderId,
      OrderStatus targetStatus,
      Instant now) {
    return TransactWriteItem.builder()
              .update(
                  OrderConsumerEventDdbRequestMapper.buildMarkStatusIfAwaitingPaymentUpdate(
                      configuredOrderTable, orderId, targetStatus, now))
              .build();
  }

  public static TransactWriteItem buildMarkStatusIfAwaitingPaymentTransactWriteItem2(
      String configuredOrderTable,
      String orderId,
      OrderStatus targetStatus,
      Instant now) {
    return TransactWriteItem.builder()
              .update(
                  OrderConsumerEventDdbRequestMapper.buildMarkOrderHistorySummaryStatusUpdate(
                      configuredOrderTable, orderId, targetStatus, now))
              .build();
  }

  public static TransactWriteItem buildMarkStatusIfAwaitingPaymentTransactWriteItem3(
      String configuredOrderTable,
      Order before,
      OrderStatus targetStatus,
      Instant now) {
    return TransactWriteItem.builder()
              .update(
                  OrderConsumerEventDdbRequestMapper.buildOrderSummaryStatusTransitionUpdate(
                      configuredOrderTable, before.getOrderedSub(), before.getStatus(), targetStatus, now))
              .build();
  }

  public static TransactWriteItem buildMarkStatusIfAwaitingPaymentTransactWriteItem4(
      String configuredOrderTable,
      Order before,
      Instant now) {
    return TransactWriteItem.builder()
                .update(
                    OrderConsumerEventDdbRequestMapper.buildProductDailyPaidSummaryUpdate(
                        configuredOrderTable, before.getTargetId(), now, now))
                .build();
  }

  public static TransactWriteItemsRequest buildMarkStatusIfAwaitingPaymentTransactWriteItems(List<TransactWriteItem> items) {
    return TransactWriteItemsRequest.builder().transactItems(items).build();
  }

  public static TransactWriteItem buildCreatePaymentPendingOrderTransactWriteItem(
      String configuredOrderTable,
      ConsumeOrderOutboxMessageResult messageResult,
      Instant now) {
    return TransactWriteItem.builder().put(buildPaymentPendingOrderPut(messageResult, now, configuredOrderTable)).build();
  }

  public static TransactWriteItem buildCreatePaymentPendingOrderTransactWriteItem2(
      String configuredOrderTable,
      ConsumeOrderOutboxMessageResult messageResult,
      Instant now) {
    return TransactWriteItem.builder()
              .put(buildPaymentPendingOrderHistorySummaryPut(messageResult, now, configuredOrderTable))
              .build();
  }

  public static TransactWriteItem buildCreatePaymentPendingOrderTransactWriteItem3(
      String configuredOrderTable,
      ConsumeOrderOutboxMessageResult messageResult,
      Instant now) {
    return TransactWriteItem.builder()
              .update(buildCreateOrderSummaryUpdate(messageResult, now, configuredOrderTable))
              .build();
  }

  public static TransactWriteItemsRequest buildCreatePaymentPendingOrderTransactWriteItems(List<TransactWriteItem> items) {
    return TransactWriteItemsRequest.builder().transactItems(items).build();
  }

  public static GetItemRequest buildFindCurrentGetItem(String configuredOrderTable, String id) {
    return GetItemRequest.builder()
                    .tableName(configuredOrderTable)
                    .key(OrderDdbAdapterSupport.pk(id))
                    .build();
  }

  public static UpdateItemRequest buildMarkExpiryDoneUpdateItem(
      String configuredOutboxTable,
      String id,
      Instant now) {
    return UpdateItemRequest.builder()
            .tableName(configuredOutboxTable)
            .key(Map.of(OrderDdbSchema.FIELD_ID, AttributeValue.fromS(id)))
            .conditionExpression(OrderDdbExpressions.CONDITION_MARK_EXPIRY_DONE)
            .updateExpression(OrderDdbExpressions.UPDATE_MARK_EXPIRY_DONE)
            .expressionAttributeNames(Map.of(OrderDdbTokens.NAME_STATUS, OrderDdbSchema.FIELD_STATUS))
            .expressionAttributeValues(
                Map.of(
                    OrderDdbTokens.VALUE_DONE,
                    AttributeValue.fromS("DONE"),
                    OrderDdbTokens.VALUE_NOW,
                    AttributeValue.fromN(Long.toString(now.toEpochMilli()))))
            .build();
  }

  private static final ZoneId AGGREGATION_ZONE = ZoneId.of("Asia/Seoul");
  private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ISO_LOCAL_DATE;

  public static Update buildMarkStatusIfAwaitingPaymentUpdate(
      String orderTable, String orderId, OrderStatus targetStatus, Instant now) {
    return Update.builder()
        .tableName(orderTable)
        .key(Map.of(OrderDdbSchema.FIELD_ID, requestS(orderId)))
        .updateExpression(OrderDdbExpressions.UPDATE_SET_MARK_PAID_IF_AWAITING_PAYMENT)
        .conditionExpression(OrderDdbExpressions.CONDITION_MARK_PAID_IF_AWAITING_PAYMENT)
        .expressionAttributeNames(
            withVersionName(
                Map.of(
                    OrderDdbTokens.NAME_STATUS, OrderDdbSchema.FIELD_STATUS,
                    OrderDdbTokens.NAME_PAID_AT, OrderDdbSchema.FIELD_PAID_AT,
                    OrderDdbTokens.NAME_UPDATED_AT, OrderDdbSchema.FIELD_UPDATED_AT)))
        .expressionAttributeValues(
            Map.of(
                OrderDdbTokens.VALUE_PAID, requestS(targetStatus.getCode()),
                OrderDdbTokens.VALUE_PREPARE, requestS(OrderStatus.PREPARE.getCode()),
                OrderDdbTokens.VALUE_PAYMENT_PENDING, requestS(OrderStatus.PAYMENT_PENDING.getCode()),
                OrderDdbTokens.VALUE_PAID_AT, requestN(now.toEpochMilli()),
                OrderDdbTokens.VALUE_UPDATED_AT, requestN(now.toEpochMilli()),
                OrderDdbTokens.VALUE_VER_INCREMENT, requestN(1L)))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();
  }

  public static Update buildMarkOrderHistorySummaryStatusUpdate(
      String orderTable, String orderId, OrderStatus targetStatus, Instant now) {
    return Update.builder()
        .tableName(orderTable)
        .key(Map.of(OrderDdbSchema.FIELD_ID, requestS(historySummaryId(orderId))))
        .updateExpression(
            OrderDdbExpressions.UPDATE_SET_PREFIX
                + OrderDdbTokens.NAME_STATUS
                + OrderDdbExpressions.OP_EQUALS
                + OrderDdbTokens.VALUE_PAID
                + ", "
                + OrderDdbTokens.NAME_PAID_AT
                + OrderDdbExpressions.OP_EQUALS
                + OrderDdbTokens.VALUE_PAID_AT
                + ", "
                + OrderDdbTokens.NAME_UPDATED_AT
                + OrderDdbExpressions.OP_EQUALS
                + OrderDdbTokens.VALUE_UPDATED_AT)
        .conditionExpression(OrderDdbExpressions.CONDITION_ATTRIBUTE_EXISTS_ID_NAME)
        .expressionAttributeNames(
            Map.of(
                OrderDdbTokens.NAME_ID, OrderDdbSchema.FIELD_ID,
                OrderDdbTokens.NAME_STATUS, OrderDdbSchema.FIELD_STATUS,
                OrderDdbTokens.NAME_PAID_AT, OrderDdbSchema.FIELD_PAID_AT,
                OrderDdbTokens.NAME_UPDATED_AT, OrderDdbSchema.FIELD_UPDATED_AT))
        .expressionAttributeValues(
            Map.of(
                OrderDdbTokens.VALUE_PAID, requestS(targetStatus.getCode()),
                OrderDdbTokens.VALUE_PAID_AT, requestN(now.toEpochMilli()),
                OrderDdbTokens.VALUE_UPDATED_AT, requestN(now.toEpochMilli())))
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
    values.put(OrderDdbTokens.VALUE_NOW, requestN(now.toEpochMilli()));
    values.put(OrderDdbTokens.VALUE_INITIAL_VER, requestN(0L));
    values.put(OrderDdbTokens.VALUE_VER_INCREMENT, requestN(1L));

    return Update.builder()
        .tableName(orderTable)
        .key(Map.of(OrderDdbSchema.FIELD_ID, requestS(OrderSummary.idOf(orderedSub))))
        .updateExpression(
            updateOrderSummaryStatusTransition(
                fromStatusCountName != null, toStatusCountName != null))
        .expressionAttributeNames(
            namesForOrderSummaryStatusTransition(fromStatusCountName, toStatusCountName))
        .expressionAttributeValues(values)
        .build();
  }

  public static Update buildTouchOrderSummaryUpdate(
      String orderTable, String orderedSub, Instant now) {
    return Update.builder()
        .tableName(orderTable)
        .key(Map.of(OrderDdbSchema.FIELD_ID, requestS(OrderSummary.idOf(orderedSub))))
        .updateExpression(
            OrderDdbExpressions.UPDATE_SET_PREFIX + OrderDdbTokens.NAME_UPDATED_AT + OrderDdbExpressions.OP_EQUALS + OrderDdbTokens.VALUE_NOW)
        .expressionAttributeNames(
            Map.of(OrderDdbTokens.NAME_UPDATED_AT, OrderDdbSchema.FIELD_UPDATED_AT))
        .expressionAttributeValues(Map.of(OrderDdbTokens.VALUE_NOW, requestN(now.toEpochMilli())))
        .build();
  }

  public static Update buildProductDailyPaidSummaryUpdate(
      String orderTable, String productId, Instant paidAt, Instant now) {
    String aggregationDate = aggregationDate(paidAt);
    Map<String, AttributeValue> values = new HashMap<>();
    values.put(OrderDdbTokens.VALUE_TARGET_ID, requestS(productId));
    values.put(OrderDdbTokens.VALUE_STATUS, requestS(aggregationDate));
    values.put(OrderDdbTokens.VALUE_NOW, requestN(now.toEpochMilli()));
    values.put(OrderDdbTokens.VALUE_VER_INCREMENT, requestN(1L));

    return Update.builder()
        .tableName(orderTable)
        .key(
            Map.of(
                OrderDdbSchema.FIELD_ID,
                requestS(OrderProductDailySummary.idOf(productId, aggregationDate))))
        .updateExpression(
            OrderDdbExpressions.UPDATE_SET_PREFIX
                + OrderDdbTokens.NAME_TARGET_ID
                + OrderDdbExpressions.CONDITION_UPDATE_CREATE_ORDER_SUMMARY
                + OrderDdbTokens.NAME_TARGET_ID
                + ", "
                + OrderDdbTokens.VALUE_TARGET_ID
                + "), "
                + OrderDdbTokens.NAME_STATUS
                + OrderDdbExpressions.CONDITION_UPDATE_CREATE_ORDER_SUMMARY
                + OrderDdbTokens.NAME_STATUS
                + ", "
                + OrderDdbTokens.VALUE_STATUS
                + "), "
                + OrderDdbTokens.NAME_CREATED_AT
                + OrderDdbExpressions.CONDITION_UPDATE_CREATE_ORDER_SUMMARY
                + OrderDdbTokens.NAME_CREATED_AT
                + ", "
                + OrderDdbTokens.VALUE_NOW
                + "), "
                + OrderDdbTokens.NAME_UPDATED_AT
                + OrderDdbExpressions.OP_EQUALS
                + OrderDdbTokens.VALUE_NOW
                + OrderDdbExpressions.OP_ADD
                + OrderDdbTokens.NAME_QUANTITY
                + " "
                + OrderDdbTokens.VALUE_VER_INCREMENT)
        .expressionAttributeNames(
            Map.of(
                OrderDdbTokens.NAME_TARGET_ID, OrderDdbSchema.FIELD_TARGET_ID,
                OrderDdbTokens.NAME_STATUS, OrderDdbSchema.FIELD_AGGREGATION_DATE,
                OrderDdbTokens.NAME_QUANTITY, OrderDdbSchema.FIELD_PAID_COUNT,
                OrderDdbTokens.NAME_CREATED_AT, OrderDdbSchema.FIELD_CREATED_AT,
                OrderDdbTokens.NAME_UPDATED_AT, OrderDdbSchema.FIELD_UPDATED_AT))
        .expressionAttributeValues(values)
        .build();
  }

  private static String statusCountAttributeName(OrderStatus status) {
    if (status == null) {
      return null;
    }
    return switch (status) {
      case PREPARE -> OrderDdbSchema.FIELD_PREPARE_COUNT;
      case PAYMENT_PENDING, PAYMENT_CONFIRMING -> OrderDdbSchema.FIELD_PAYMENT_PENDING_COUNT;
      case PAID -> OrderDdbSchema.FIELD_PAID_COUNT;
      case FULFILLMENT_REQUESTED -> null;
      case SHIPPING -> OrderDdbSchema.FIELD_SHIPPING_COUNT;
      case COMPLETED -> OrderDdbSchema.FIELD_COMPLETED_COUNT;
      case CONFIRMED -> OrderDdbSchema.FIELD_CONFIRMED_COUNT;
      case REJECTED -> OrderDdbSchema.FIELD_REJECTED_COUNT;
      case REFUNDING -> OrderDdbSchema.FIELD_REFUNDING_COUNT;
      case CANCELLED -> OrderDdbSchema.FIELD_CANCELLED_COUNT;
      case REFUNDED -> OrderDdbSchema.FIELD_REFUNDED_COUNT;
    };
  }

  private static String historySummaryId(String orderId) {
    return OrderHistorySummary.ID_PREFIX + orderId;
  }

  private static Map<String, String> withVersionName(Map<String, String> names) {
    Map<String, String> copy = new HashMap<>(names);
    copy.put(OrderDdbTokens.NAME_VER, OrderDdbSchema.FIELD_VER);
    return copy;
  }

  private static String updateOrderSummaryStatusTransition(
      boolean hasFromStatus, boolean hasToStatus) {
    String expression = OrderDdbExpressions.UPDATE_SET_PREFIX + OrderDdbTokens.NAME_UPDATED_AT + OrderDdbExpressions.OP_EQUALS + OrderDdbTokens.VALUE_NOW;
    if (hasFromStatus) {
      expression +=
          ", "
              + OrderDdbTokens.NAME_FIELD_PREFIX
              + "From"
              + OrderDdbExpressions.CONDITION_UPDATE_CREATE_ORDER_SUMMARY
              + OrderDdbTokens.NAME_FIELD_PREFIX
              + "From"
              + ", "
              + OrderDdbTokens.VALUE_INITIAL_VER
              + ") - "
              + OrderDdbTokens.VALUE_VER_INCREMENT;
    }
    if (hasToStatus) {
      expression +=
          ", "
              + OrderDdbTokens.NAME_FIELD_PREFIX
              + "To"
              + OrderDdbExpressions.CONDITION_UPDATE_CREATE_ORDER_SUMMARY
              + OrderDdbTokens.NAME_FIELD_PREFIX
              + "To"
              + ", "
              + OrderDdbTokens.VALUE_INITIAL_VER
              + ") + "
              + OrderDdbTokens.VALUE_VER_INCREMENT;
    }
    return expression;
  }

  private static Map<String, String> namesForOrderSummaryStatusTransition(
      String fromStatusCountName, String toStatusCountName) {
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

  private static String aggregationDate(Instant paidAt) {
    return DATE_FORMATTER.format(paidAt.atZone(AGGREGATION_ZONE).toLocalDate());
  }

  private static AttributeValue requestS(String value) {
    return AttributeValue.fromS(value);
  }

  private static AttributeValue requestN(long value) {
    return AttributeValue.fromN(Long.toString(value));
  }

}
