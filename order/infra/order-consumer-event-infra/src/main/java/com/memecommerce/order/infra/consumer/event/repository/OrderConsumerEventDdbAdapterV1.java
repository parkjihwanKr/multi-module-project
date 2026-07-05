package com.memecommerce.order.infra.consumer.event.repository;

import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderHistorySummary;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.entity.OrderSummary;
import com.memecommerce.order.domain.entity.OrderType;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.infra.consumer.event.mapper.OrderConsumerTxnRequestMapper;
import com.memecommerce.order.infra.ddb.constants.OrderDdbExpressions;
import com.memecommerce.order.infra.ddb.constants.OrderDdbTokens;
import com.memecommerce.order.infra.ddb.mapper.OrderItemMapper;
import com.memecommerce.order.infra.ddb.mapper.OrderOutboxEventRequestMapper;
import com.memecommerce.order.infra.ddb.schema.OrderDdbSchema;
import com.memecommerce.order.infra.ddb.supoort.OrderRepositorySupport;
import com.memecommerce.order.port.consumer.event.usecase.result.ConsumeOrderOutboxMessageResult;
import java.math.BigDecimal;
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
import software.amazon.awssdk.services.dynamodb.model.Put;
import software.amazon.awssdk.services.dynamodb.model.ReturnValuesOnConditionCheckFailure;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItem;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsRequest;
import software.amazon.awssdk.services.dynamodb.model.TransactionCanceledException;

public class OrderConsumerEventDdbAdapterV1 {
  private final DynamoDbClient dynamoDbClient;
  private final String orderTable;
  private final String outboxTable;

  public OrderConsumerEventDdbAdapterV1(
      DynamoDbClient dynamoDbClient,
      String orderTable,
      String outboxTable) {
    this.dynamoDbClient = OrderRepositorySupport.requireDynamoDbClient(dynamoDbClient);
    this.orderTable = OrderRepositorySupport.requireTable(orderTable);
    this.outboxTable = OrderRepositorySupport.requireTable(outboxTable);
  }

  public Order markStatusIfAwaitingPayment(String orderId, String nextStatus) {
    OrderStatus targetStatus =
        OrderStatus.findByCodeOrName(nextStatus)
            .orElseThrow(() -> new OrderCustomException(OrderExceptionCode.INVALID_STATUS));
    Instant now = Instant.now();

    try {
      Order before = findCurrent(orderId);
      if (before == null) {
        throw new OrderCustomException(OrderExceptionCode.NOT_FOUND);
      }

      List<TransactWriteItem> items = new ArrayList<>();
      items.add(
          TransactWriteItem.builder()
              .update(
                  OrderConsumerTxnRequestMapper.buildMarkStatusIfAwaitingPaymentUpdate(
                      orderTable, orderId, targetStatus, now))
              .build());
      items.add(
          TransactWriteItem.builder()
              .update(
                  OrderConsumerTxnRequestMapper.buildMarkOrderHistorySummaryStatusUpdate(
                      orderTable, orderId, targetStatus, now))
              .build());
      items.add(
          TransactWriteItem.builder()
              .update(
                  OrderConsumerTxnRequestMapper.buildOrderSummaryStatusTransitionUpdate(
                      orderTable, before.getOrderedSub(), before.getStatus(), targetStatus, now))
              .build());
      if (targetStatus == OrderStatus.PAID) {
        items.add(
            TransactWriteItem.builder()
                .update(
                    OrderConsumerTxnRequestMapper.buildProductDailyPaidSummaryUpdate(
                        orderTable, before.getTargetId(), now, now))
                .build());
      }

      dynamoDbClient.transactWriteItems(
          TransactWriteItemsRequest.builder().transactItems(items).build());

      Order current = findCurrent(orderId);
      if (current == null) {
        throw new OrderCustomException(OrderExceptionCode.NOT_FOUND);
      }
      return current;
    } catch (TransactionCanceledException | ConditionalCheckFailedException ex) {
      Order current = findCurrent(orderId);
      if (current != null && current.getStatus() == targetStatus) {
        return current;
      }
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
  }

  public void createPaymentPendingOrder(
      ConsumeOrderOutboxMessageResult messageResult, Instant now) {
    try {
      List<TransactWriteItem> items = new ArrayList<>();
      items.add(TransactWriteItem.builder()
          .put(buildPaymentPendingOrderPut(messageResult, now))
          .build());
      items.add(TransactWriteItem.builder()
          .put(buildPaymentPendingOrderHistorySummaryPut(messageResult, now))
          .build());
      items.add(TransactWriteItem.builder()
          .update(buildCreateOrderSummaryUpdate(messageResult, now))
          .build());

      dynamoDbClient.transactWriteItems(
          TransactWriteItemsRequest.builder().transactItems(items).build());
    } catch (TransactionCanceledException | ConditionalCheckFailedException ex) {
      Order current = findCurrent(messageResult.getOrderId());
      if (current != null && current.getStatus() == OrderStatus.PAYMENT_PENDING) {
        return;
      }
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
  }

  public boolean tryMarkOutboxProcessing(String outboxId, Instant now) {
    try {
      dynamoDbClient.updateItem(
          OrderOutboxEventRequestMapper.buildTryOutboxProcessingUpdate(outboxTable, outboxId, now));
      return true;
    } catch (ConditionalCheckFailedException e) {
      return false;
    }
  }

  public void markOutboxDone(String outboxId, Instant now) {
    updateRequired(() -> dynamoDbClient.updateItem(
        OrderOutboxEventRequestMapper.buildOutboxDoneUpdate(outboxTable, outboxId, now)));
  }

  public void markOutboxFailed(String outboxId, String lastError, Instant now) {
    updateRequired(() -> dynamoDbClient.updateItem(
        OrderOutboxEventRequestMapper.buildOutboxFailedUpdate(
            outboxTable, outboxId, lastError, now)));
  }

  private Order findCurrent(String id) {
    Map<String, AttributeValue> item =
        dynamoDbClient.getItem(
                GetItemRequest.builder()
                    .tableName(orderTable)
                    .key(OrderRepositorySupport.pk(id))
                    .build())
            .item();

    if (item == null || item.isEmpty()) return null;
    return OrderItemMapper.toDomain(item);
  }

  private Put buildPaymentPendingOrderPut(
      ConsumeOrderOutboxMessageResult messageResult, Instant now) {
    Map<String, AttributeValue> item = new HashMap<>();
    item.put(OrderDdbSchema.FIELD_ID, s(requireNonBlank("orderId", messageResult.getOrderId())));
    item.put(OrderDdbSchema.FIELD_ORDER_TYPE, s(orderType(messageResult).getCode()));
    item.put(OrderDdbSchema.FIELD_IDEMPOTENCY_KEY, s(requireNonBlank(
        "idempotencyKey", messageResult.getIdempotencyKey())));
    item.put(OrderDdbSchema.FIELD_STATUS, s(OrderStatus.PAYMENT_PENDING.getCode()));
    item.put(OrderDdbSchema.FIELD_TARGET_ID, s(requireNonBlank("targetId", messageResult.getTargetId())));
    item.put(OrderDdbSchema.FIELD_ORDERED_SUB, s(requireNonBlank("orderedSub", messageResult.getOrderedSub())));
    putStringIfNotBlank(item, OrderDdbSchema.FIELD_ITEM_NAME, messageResult.getItemName());
    putStringIfNotBlank(
        item, OrderDdbSchema.FIELD_ITEM_COVER_IMAGE_KEY, messageResult.getItemCoverImageKey());
    item.put(OrderDdbSchema.FIELD_QUANTITY, n(quantity(messageResult)));
    item.put(OrderDdbSchema.FIELD_PRICE, n(amount(messageResult)));
    item.put(OrderDdbSchema.FIELD_TOTAL_PRICE, n(amount(messageResult)));
    item.put(OrderDdbSchema.FIELD_CREATED_AT, n(now.toEpochMilli()));
    item.put(OrderDdbSchema.FIELD_UPDATED_AT, n(now.toEpochMilli()));
    item.put(OrderDdbSchema.FIELD_VER, n(0L));
    item.put(OrderDdbSchema.FIELD_IS_DELETED, AttributeValue.fromBool(false));

    return Put.builder()
        .tableName(orderTable)
        .item(item)
        .conditionExpression(OrderDdbExpressions.CONDITION_ATTRIBUTE_NOT_EXISTS_PK)
        .expressionAttributeNames(Map.of(OrderDdbTokens.NAME_PK, OrderDdbSchema.FIELD_ID))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();
  }

  private Put buildPaymentPendingOrderHistorySummaryPut(
      ConsumeOrderOutboxMessageResult messageResult, Instant now) {
    Map<String, AttributeValue> item = new HashMap<>();
    item.put(OrderDdbSchema.FIELD_ID, s(OrderHistorySummary.ID_PREFIX + messageResult.getOrderId()));
    item.put(OrderDdbSchema.FIELD_ORDERED_SUB, s(messageResult.getOrderedSub()));
    item.put(OrderDdbSchema.FIELD_ORDER_TYPE, s(orderType(messageResult).getCode()));
    item.put(OrderDdbSchema.FIELD_TARGET_ID, s(messageResult.getTargetId()));
    putStringIfNotBlank(item, OrderDdbSchema.FIELD_ITEM_NAME, messageResult.getItemName());
    putStringIfNotBlank(
        item, OrderDdbSchema.FIELD_ITEM_COVER_IMAGE_KEY, messageResult.getItemCoverImageKey());
    item.put(OrderDdbSchema.FIELD_STATUS, s(OrderStatus.PAYMENT_PENDING.getCode()));
    item.put(OrderDdbSchema.FIELD_TOTAL_PRICE, n(amount(messageResult)));
    item.put(OrderDdbSchema.FIELD_QUANTITY, n(quantity(messageResult)));
    item.put(OrderDdbSchema.FIELD_CREATED_AT, n(now.toEpochMilli()));
    item.put(OrderDdbSchema.FIELD_UPDATED_AT, n(now.toEpochMilli()));

    return Put.builder()
        .tableName(orderTable)
        .item(item)
        .conditionExpression(OrderDdbExpressions.CONDITION_ATTRIBUTE_NOT_EXISTS_PK)
        .expressionAttributeNames(Map.of(OrderDdbTokens.NAME_PK, OrderDdbSchema.FIELD_ID))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();
  }

  private software.amazon.awssdk.services.dynamodb.model.Update buildCreateOrderSummaryUpdate(
      ConsumeOrderOutboxMessageResult messageResult, Instant now) {
    Map<String, AttributeValue> values = new HashMap<>();
    values.put(OrderDdbTokens.VALUE_SUB, s(messageResult.getOrderedSub()));
    values.put(OrderDdbTokens.VALUE_NOW, n(now.toEpochMilli()));
    values.put(OrderDdbTokens.VALUE_INITIAL_VER, n(0L));
    values.put(OrderDdbTokens.VALUE_VER_INCREMENT, n(1L));

    return software.amazon.awssdk.services.dynamodb.model.Update.builder()
        .tableName(orderTable)
        .key(Map.of(OrderDdbSchema.FIELD_ID, s(OrderSummary.idOf(messageResult.getOrderedSub()))))
        .updateExpression(updateCreateOrderSummary())
        .expressionAttributeNames(namesForCreateOrderSummary())
        .expressionAttributeValues(values)
        .build();
  }

  private static String updateCreateOrderSummary() {
    return "SET "
        + OrderDdbTokens.NAME_SUB + " = if_not_exists(" + OrderDdbTokens.NAME_SUB
        + ", " + OrderDdbTokens.VALUE_SUB + "), "
        + OrderDdbTokens.NAME_UPDATED_AT + " = " + OrderDdbTokens.VALUE_NOW + ", "
        + OrderDdbTokens.NAME_CREATED_AT + " = if_not_exists(" + OrderDdbTokens.NAME_CREATED_AT
        + ", " + OrderDdbTokens.VALUE_NOW + "), "
        + OrderDdbTokens.NAME_FIELD_PREFIX + "total"
        + " = if_not_exists(" + OrderDdbTokens.NAME_FIELD_PREFIX + "total"
        + ", " + OrderDdbTokens.VALUE_INITIAL_VER + ") + " + OrderDdbTokens.VALUE_VER_INCREMENT
        + ", " + OrderDdbTokens.NAME_FIELD_PREFIX + "paymentPending"
        + " = if_not_exists(" + OrderDdbTokens.NAME_FIELD_PREFIX + "paymentPending"
        + ", " + OrderDdbTokens.VALUE_INITIAL_VER + ") + " + OrderDdbTokens.VALUE_VER_INCREMENT;
  }

  private static Map<String, String> namesForCreateOrderSummary() {
    Map<String, String> names = new LinkedHashMap<>();
    names.put(OrderDdbTokens.NAME_SUB, OrderDdbSchema.FIELD_USER_SUB);
    names.put(OrderDdbTokens.NAME_CREATED_AT, OrderDdbSchema.FIELD_CREATED_AT);
    names.put(OrderDdbTokens.NAME_UPDATED_AT, OrderDdbSchema.FIELD_UPDATED_AT);
    names.put(OrderDdbTokens.NAME_FIELD_PREFIX + "total", OrderDdbSchema.FIELD_TOTAL_COUNT);
    names.put(
        OrderDdbTokens.NAME_FIELD_PREFIX + "paymentPending",
        OrderDdbSchema.FIELD_PAYMENT_PENDING_COUNT);
    return names;
  }

  private static OrderType orderType(ConsumeOrderOutboxMessageResult messageResult) {
    return OrderType.findByCodeOrName(messageResult.getOrderType())
        .or(() -> OrderType.findByCodeOrName(messageResult.getTargetType()))
        .orElse(OrderType.PROMOTION);
  }

  private static long quantity(ConsumeOrderOutboxMessageResult messageResult) {
    Long quantity = messageResult.getReservedQty();
    if (quantity == null || quantity <= 0L) {
      throw new IllegalArgumentException("quantity must be positive");
    }
    return quantity;
  }

  private static BigDecimal amount(ConsumeOrderOutboxMessageResult messageResult) {
    Long amount = messageResult.getAmount();
    if (amount == null || amount <= 0L) {
      throw new IllegalArgumentException("amount must be positive");
    }
    return BigDecimal.valueOf(amount);
  }

  private static String requireNonBlank(String fieldName, String value) {
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException(fieldName + " must not be blank");
    }
    return value;
  }

  private static void putStringIfNotBlank(
      Map<String, AttributeValue> item, String fieldName, String value) {
    if (value != null && !value.isBlank()) {
      item.put(fieldName, s(value));
    }
  }

  private static AttributeValue s(String value) {
    return AttributeValue.fromS(value);
  }

  private static AttributeValue n(long value) {
    return AttributeValue.fromN(Long.toString(value));
  }

  private static AttributeValue n(BigDecimal value) {
    return AttributeValue.fromN(value.toPlainString());
  }

  private static void updateRequired(Runnable update) {
    try {
      update.run();
    } catch (ConditionalCheckFailedException e) {
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
  }
}
