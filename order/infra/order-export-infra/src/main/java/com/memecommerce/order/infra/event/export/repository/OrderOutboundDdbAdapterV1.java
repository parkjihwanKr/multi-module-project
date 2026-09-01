package com.memecommerce.order.infra.event.export.repository;

import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderHistorySummary;
import com.memecommerce.order.domain.entity.OrderProductDailySummary;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.entity.OrderSummary;
import com.memecommerce.order.domain.entity.OrderType;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.infra.ddb.constants.OrderDdbExpressions;
import com.memecommerce.order.infra.ddb.constants.OrderDdbTokens;
import com.memecommerce.order.infra.ddb.constants.OrderIndexHint;
import com.memecommerce.order.infra.ddb.mapper.OrderItemMapper;
import com.memecommerce.order.infra.ddb.outbox.OrderOutboxStatus;
import com.memecommerce.order.infra.ddb.outbox.OrderOutboxType;
import com.memecommerce.order.infra.ddb.schema.OrderDdbSchema;
import com.memecommerce.order.infra.event.export.constants.OrderOutboxOutboundDdbExpressions;
import com.memecommerce.order.infra.event.export.constants.OrderOutboxOutboundDdbTokens;
import com.memecommerce.order.infra.event.export.validator.OrderOutboundValidator;
import com.memecommerce.order.port.export.usecase.command.PutPaymentConfirmedOrderOutboxCommand;
import com.memecommerce.order.port.export.usecase.command.PutPaymentPaymentPendingOrderOutboxCommand;
import com.memecommerce.order.port.export.usecase.command.PutRefundRequestedOrderOutboxCommand;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryResponse;
import software.amazon.awssdk.services.dynamodb.model.ReturnValuesOnConditionCheckFailure;
import software.amazon.awssdk.services.dynamodb.model.Select;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItem;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsRequest;
import software.amazon.awssdk.services.dynamodb.model.TransactionCanceledException;
import software.amazon.awssdk.services.dynamodb.model.Update;

public class OrderOutboundDdbAdapterV1 {

  private final DynamoDbClient dynamoDbClient;
  private final String orderTable;
  private final String outboxTable;
  private final OrderOutboundValidator validator;

  public OrderOutboundDdbAdapterV1(
      DynamoDbClient dynamoDbClient, String orderTable,
      String outboxTable, OrderOutboundValidator validator) {
    this.dynamoDbClient = dynamoDbClient;
    this.orderTable = orderTable;
    this.outboxTable = outboxTable;
    this.validator = validator;
  }

  public void putOutboxRequested(PutPaymentConfirmedOrderOutboxCommand command, Instant now) {
    validator.validatePaymentConfirmedOutbox(command, now);

    PutItemRequest put = PutItemRequest.builder()
        .tableName(outboxTable)
        .item(paymentConfirmedOutboxItem(command, now))
        .conditionExpression(OrderOutboxOutboundDdbExpressions.CONDITION_ATTRIBUTE_NOT_EXISTS_ID_NAME)
        .expressionAttributeNames(Map.of(OrderOutboxOutboundDdbTokens.NAME_ID, OrderDdbSchema.OUTBOX_FIELD_ID))
        .build();

    try {
      dynamoDbClient.putItem(put);
    } catch (ConditionalCheckFailedException ccfe) {
      return;
    }
  }

  public void putPaymentPendingOutbox(
      PutPaymentPaymentPendingOrderOutboxCommand command, Instant now) {
    PutItemRequest put = PutItemRequest.builder()
        .tableName(outboxTable)
        .item(paymentPendingOutboxItem(command, now))
        .conditionExpression(OrderOutboxOutboundDdbExpressions.CONDITION_ATTRIBUTE_NOT_EXISTS_ID_NAME)
        .expressionAttributeNames(Map.of(
            OrderOutboxOutboundDdbTokens.NAME_ID, OrderDdbSchema.OUTBOX_FIELD_ID))
        .build();

    try {
      dynamoDbClient.putItem(put);
    } catch (ConditionalCheckFailedException ignored) {
      return;
    }
  }

  public Order putRefundRequestedOutbox(
      PutRefundRequestedOrderOutboxCommand command, Instant now) {
    Order order = findLatestPaidByTarget(command.getTargetType(), command.getTargetId())
        .orElseThrow(() -> new OrderCustomException(OrderExceptionCode.NOT_FOUND));

    if (OrderStatus.REFUNDING == order.getStatus() || OrderStatus.REFUNDED == order.getStatus()) {
      if (!command.getIdempotencyKey().equals(order.getIdempotencyKey())) {
        throw new OrderCustomException(OrderExceptionCode.NOT_MATCH_IDEMPOTENCY_KEY);
      }
      return order;
    }

    String outboxId =
        OrderOutboxType.TYPE_REFUND_REQUESTED.getCode()
            + OrderDdbSchema.OUTBOX_ID_DELIMITER
            + order.getId();

    try {
      dynamoDbClient.transactWriteItems(
          TransactWriteItemsRequest.builder()
              .transactItems(
                  TransactWriteItem.builder()
                      .update(refundOrderUpdate(order, command, now))
                      .build(),
                  TransactWriteItem.builder()
                      .put(refundRequestedOutboxPut(order, command, outboxId, now))
                      .build())
              .build());
      return findById(order.getId())
          .orElseThrow(() -> new OrderCustomException(OrderExceptionCode.NOT_FOUND));
    } catch (TransactionCanceledException exception) {
      Order latest = findById(order.getId())
          .orElseThrow(() -> new OrderCustomException(OrderExceptionCode.NOT_FOUND));
      if ((OrderStatus.REFUNDING == latest.getStatus() || OrderStatus.REFUNDED == latest.getStatus())
          && command.getIdempotencyKey().equals(latest.getIdempotencyKey())) {
        return latest;
      }
      if (OrderStatus.REFUNDING == latest.getStatus() || OrderStatus.REFUNDED == latest.getStatus()) {
        throw new OrderCustomException(OrderExceptionCode.NOT_MATCH_IDEMPOTENCY_KEY);
      }
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
  }

  public Optional<Order> findById(String id) {
    validator.validateFindById(id);

    Map<String, AttributeValue> item =
        dynamoDbClient.getItem(
                GetItemRequest.builder()
                    .tableName(orderTable)
                    .key(Map.of(OrderDdbSchema.FIELD_ID, AttributeValue.fromS(id)))
                    .build())
            .item();

    if (item == null || item.isEmpty()) {
      return Optional.empty();
    }

    return Optional.of(OrderItemMapper.toDomain(item));
  }

  public boolean hasPurchasedCatalogItem(
      String orderedSub, String targetItemId, String currentOrderId) {
    validator.validatePurchasedCatalogItemQuery(orderedSub, targetItemId, currentOrderId);

    Map<String, AttributeValue> exclusiveStartKey = null;
    do {
      QueryRequest.Builder request =
          QueryRequest.builder()
              .tableName(orderTable)
              .indexName(OrderIndexHint.ORDERED_SUB_TARGET_ID_INDEX)
              .keyConditionExpression("#orderedSub = :orderedSub AND #targetId = :targetId")
              .filterExpression(
                  "#id <> :currentOrderId AND #status IN (:paid, :shipping, :completed, :confirmed)")
              .expressionAttributeNames(
                  Map.of(
                      "#orderedSub", OrderDdbSchema.FIELD_ORDERED_SUB,
                      "#targetId", OrderDdbSchema.FIELD_TARGET_ID,
                      "#id", OrderDdbSchema.FIELD_ID,
                      "#status", OrderDdbSchema.FIELD_STATUS))
              .expressionAttributeValues(
                  Map.of(
                      ":orderedSub", AttributeValue.fromS(orderedSub),
                      ":targetId", AttributeValue.fromS(targetItemId),
                      ":currentOrderId", AttributeValue.fromS(currentOrderId),
                      ":paid", AttributeValue.fromS(OrderStatus.PAID.getCode()),
                      ":shipping", AttributeValue.fromS(OrderStatus.SHIPPING.getCode()),
                      ":completed", AttributeValue.fromS(OrderStatus.COMPLETED.getCode()),
                      ":confirmed", AttributeValue.fromS(OrderStatus.CONFIRMED.getCode())))
              .select(Select.COUNT)
              .limit(1);

      if (exclusiveStartKey != null && !exclusiveStartKey.isEmpty()) {
        request.exclusiveStartKey(exclusiveStartKey);
      }

      QueryResponse response = dynamoDbClient.query(request.build());
      if (response.count() > 0) {
        return true;
      }
      exclusiveStartKey = response.lastEvaluatedKey();
    } while (exclusiveStartKey != null && !exclusiveStartKey.isEmpty());

    return false;
  }

  private Optional<Order> findLatestPaidByTarget(String targetType, String targetId) {
    Map<String, AttributeValue> exclusiveStartKey = null;
    do {
      QueryRequest.Builder request =
          QueryRequest.builder()
              .tableName(orderTable)
              .indexName(OrderIndexHint.TARGET_ID_PAID_AT_INDEX)
              .keyConditionExpression("#targetId = :targetId")
              .filterExpression(
                  "#orderType = :orderType"
                      + " AND #status IN (:paid, :shipping, :completed, :refunding, :refunded)")
              .expressionAttributeNames(Map.of(
                  "#targetId", OrderDdbSchema.FIELD_TARGET_ID,
                  "#orderType", OrderDdbSchema.FIELD_ORDER_TYPE,
                  "#status", OrderDdbSchema.FIELD_STATUS))
              .expressionAttributeValues(
                  Map.of(
                      ":targetId", AttributeValue.fromS(targetId),
                      ":orderType", AttributeValue.fromS(targetType),
                      ":paid", AttributeValue.fromS(OrderStatus.PAID.getCode()),
                      ":shipping", AttributeValue.fromS(OrderStatus.SHIPPING.getCode()),
                      ":completed", AttributeValue.fromS(OrderStatus.COMPLETED.getCode()),
                      ":refunding", AttributeValue.fromS(OrderStatus.REFUNDING.getCode()),
                      ":refunded", AttributeValue.fromS(OrderStatus.REFUNDED.getCode())))
              .scanIndexForward(false)
              .limit(10);

      if (exclusiveStartKey != null && !exclusiveStartKey.isEmpty()) {
        request.exclusiveStartKey(exclusiveStartKey);
      }

      QueryResponse response = dynamoDbClient.query(request.build());
      if (response.items() != null && !response.items().isEmpty()) {
        return Optional.of(OrderItemMapper.toDomain(response.items().get(0)));
      }
      exclusiveStartKey = response.lastEvaluatedKey();
    } while (exclusiveStartKey != null && !exclusiveStartKey.isEmpty());

    return Optional.empty();
  }

  public long countPaidByTargetIdUntil(String targetId, Instant paidUntil) {
    validator.validateProductPaidUntil(targetId, paidUntil);

    long count = 0L;
    Map<String, AttributeValue> exclusiveStartKey = null;
    do {
      QueryRequest.Builder request =
          QueryRequest.builder()
              .tableName(orderTable)
              .indexName(OrderIndexHint.TARGET_ID_PAID_AT_INDEX)
              .keyConditionExpression("targetId = :targetId AND paidAt <= :paidUntil")
              .expressionAttributeValues(
                  Map.of(
                      ":targetId", AttributeValue.fromS(targetId),
                      ":paidUntil", AttributeValue.fromN(Long.toString(paidUntil.toEpochMilli()))))
              .select(Select.COUNT);

      if (exclusiveStartKey != null && !exclusiveStartKey.isEmpty()) {
        request.exclusiveStartKey(exclusiveStartKey);
      }

      QueryResponse response = dynamoDbClient.query(request.build());
      count += response.count();
      exclusiveStartKey = response.lastEvaluatedKey();
    } while (exclusiveStartKey != null && !exclusiveStartKey.isEmpty());

    return count;
  }

  public long countPaidByTargetIdOnDate(String targetId, LocalDate aggregationDate) {
    if (targetId == null || targetId.isBlank() || aggregationDate == null) {
      return 0L;
    }

    Map<String, AttributeValue> item =
        dynamoDbClient.getItem(
                GetItemRequest.builder()
                    .tableName(orderTable)
                    .key(Map.of(
                        OrderDdbSchema.FIELD_ID,
                        AttributeValue.fromS(
                            OrderProductDailySummary.idOf(
                                targetId, aggregationDate.toString()))))
                    .consistentRead(true)
                    .build())
            .item();

    if (item == null || item.isEmpty()) {
      return 0L;
    }

    AttributeValue paidCount = item.get(OrderDdbSchema.FIELD_PAID_COUNT);
    if (paidCount == null || paidCount.n() == null || paidCount.n().isBlank()) {
      return 0L;
    }
    return Long.parseLong(paidCount.n());
  }

  public Optional<OrderSummary> findSummaryBySub(String sub) {
    Map<String, AttributeValue> item =
        dynamoDbClient.getItem(
                GetItemRequest.builder()
                    .tableName(orderTable)
                    .key(Map.of(
                        OrderDdbSchema.FIELD_ID,
                        AttributeValue.fromS(OrderSummary.idOf(sub))))
                    .consistentRead(true)
                    .build())
            .item();

    if (item == null || item.isEmpty()) {
      return Optional.empty();
    }

    return Optional.of(toOrderSummary(item));
  }

  public List<OrderHistorySummary> findRecentHistorySummariesBySub(String sub, int limit) {
    if (limit <= 0) {
      return List.of();
    }

    List<OrderHistorySummary> histories = new ArrayList<>();
    Map<String, AttributeValue> exclusiveStartKey = null;

    do {
      QueryRequest.Builder queryBuilder =
          QueryRequest.builder()
              .tableName(orderTable)
              .indexName(OrderIndexHint.ORDERED_SUB_CREATED_AT_INDEX)
              .keyConditionExpression(OrderDdbExpressions.KEY_CONDITION_ORDERED_SUB)
              .filterExpression("begins_with(" + OrderDdbTokens.NAME_ID + ", :historyPrefix)")
              .expressionAttributeNames(Map.of(
                  OrderDdbTokens.NAME_ID, OrderDdbSchema.FIELD_ID))
              .expressionAttributeValues(Map.of(
                  OrderDdbTokens.VALUE_ORDERED_SUB, AttributeValue.fromS(sub),
                  ":historyPrefix", AttributeValue.fromS(OrderHistorySummary.ID_PREFIX)))
              .scanIndexForward(false)
              .limit(Math.max(limit * 2, 10));

      if (exclusiveStartKey != null && !exclusiveStartKey.isEmpty()) {
        queryBuilder.exclusiveStartKey(exclusiveStartKey);
      }

      QueryResponse response = dynamoDbClient.query(queryBuilder.build());
      if (response.items() != null && !response.items().isEmpty()) {
        response.items().stream()
            .map(OrderOutboundDdbAdapterV1::toOrderHistorySummary)
            .limit(limit - histories.size())
            .forEach(histories::add);
      }

      exclusiveStartKey = response.lastEvaluatedKey();
    } while (histories.size() < limit
        && exclusiveStartKey != null
        && !exclusiveStartKey.isEmpty());

    return List.copyOf(histories);
  }

  public static Map<String, AttributeValue> paymentConfirmedOutboxItem(
      PutPaymentConfirmedOrderOutboxCommand command, Instant now) {
    String outboxId = paymentConfirmedOutboxId(command);
    Map<String, AttributeValue> item = new HashMap<>();
    item.put(OrderDdbSchema.OUTBOX_FIELD_ID, s(outboxId));
    item.put(OrderDdbSchema.OUTBOX_FIELD_ORDER_ID, s(command.getOrderId()));
    item.put(OrderDdbSchema.OUTBOX_FIELD_ORDER_TYPE, s(OrderType.PRODUCT.getCode()));
    item.put(OrderDdbSchema.OUTBOX_FIELD_TARGET_ID, s(command.getTargetId()));
    item.put(OrderDdbSchema.OUTBOX_FIELD_QTY, n(command.getProductQty()));
    item.put(OrderDdbSchema.OUTBOX_FIELD_ORDERED_SUB, s(command.getOrderedSub()));
    item.put(OrderDdbSchema.OUTBOX_FIELD_IDEMPOTENCY_KEY, s(command.getIdempotencyKey()));
    item.put(OrderDdbSchema.OUTBOX_FIELD_PAYMENT_ID, s(command.getPaymentId()));
    item.put(OrderDdbSchema.OUTBOX_FIELD_PAYMENT_KEY, s(command.getPaymentKey()));
    item.put(OrderDdbSchema.OUTBOX_FIELD_AMOUNT, n(command.getAmount()));
    item.put(OrderDdbSchema.OUTBOX_FIELD_CURRENCY, s(command.getCurrency()));
    item.put(OrderDdbSchema.OUTBOX_FIELD_TYPE, s(OrderDdbSchema.OUTBOX_TYPE_PAYMENT_CONFIRMED));
    item.put(OrderDdbSchema.OUTBOX_FIELD_STATUS, s(OrderDdbSchema.OUTBOX_STATUS_PENDING));
    item.put(OrderDdbSchema.OUTBOX_FIELD_NEXT_STATUS, s(command.getNextStatus()));
    item.put(OrderDdbSchema.OUTBOX_FIELD_PAYLOAD, s(paymentConfirmedPayload(command, outboxId, now)));
    item.put(OrderDdbSchema.OUTBOX_FIELD_CREATED_AT, n(now.toEpochMilli()));
    item.put(OrderDdbSchema.OUTBOX_FIELD_UPDATED_AT, n(now.toEpochMilli()));
    item.put(OrderDdbSchema.OUTBOX_FIELD_LAST_ERROR, s(OrderDdbSchema.EMPTY));
    return item;
  }

  public static Map<String, AttributeValue> paymentPendingOutboxItem(
      PutPaymentPaymentPendingOrderOutboxCommand command, Instant now) {
    String outboxId = paymentPendingOutboxId(command);
    Map<String, AttributeValue> item = new HashMap<>();
    item.put(OrderDdbSchema.OUTBOX_FIELD_ID, s(outboxId));
    item.put(OrderDdbSchema.OUTBOX_FIELD_ORDER_ID, s(command.getOrderId()));
    item.put(OrderDdbSchema.OUTBOX_FIELD_ORDER_TYPE, s(command.getOrderType()));
    item.put(OrderDdbSchema.OUTBOX_FIELD_TARGET_TYPE, s(command.getTargetType()));
    item.put(OrderDdbSchema.OUTBOX_FIELD_TARGET_ID, s(command.getTargetId()));
    item.put(OrderDdbSchema.OUTBOX_FIELD_QTY, n(command.getQuantity()));
    item.put(OrderDdbSchema.OUTBOX_FIELD_ORDERED_SUB, s(command.getOrderedSub()));
    item.put(OrderDdbSchema.OUTBOX_FIELD_IDEMPOTENCY_KEY, s(command.getIdempotencyKey()));
    item.put(OrderDdbSchema.OUTBOX_FIELD_AMOUNT, n(command.getAmount()));
    item.put(OrderDdbSchema.OUTBOX_FIELD_CURRENCY, s(command.getCurrency()));
    item.put(OrderDdbSchema.OUTBOX_FIELD_TYPE, s(OrderDdbSchema.OUTBOX_TYPE_PAYMENT_PENDING));
    item.put(OrderDdbSchema.OUTBOX_FIELD_STATUS, s(OrderDdbSchema.OUTBOX_STATUS_PENDING));
    item.put(OrderDdbSchema.OUTBOX_FIELD_NEXT_STATUS, s(command.getNextStatus()));
    item.put(OrderDdbSchema.OUTBOX_FIELD_PAYLOAD, s(paymentPendingPayload(command, outboxId, now)));
    item.put(OrderDdbSchema.OUTBOX_FIELD_CREATED_AT, n(now.toEpochMilli()));
    item.put(OrderDdbSchema.OUTBOX_FIELD_UPDATED_AT, n(now.toEpochMilli()));
    item.put(OrderDdbSchema.OUTBOX_FIELD_LAST_ERROR, s(OrderDdbSchema.EMPTY));
    return item;
  }

  private Update refundOrderUpdate(
      Order order, PutRefundRequestedOrderOutboxCommand command, Instant now) {
    return Update.builder()
        .tableName(orderTable)
        .key(Map.of(OrderDdbSchema.FIELD_ID, s(order.getId())))
        .updateExpression(OrderDdbExpressions.UPDATE_SET_REFUND_SYNC)
        .conditionExpression(OrderDdbExpressions.CONDITION_REFUND_SYNC_ORDER_ALLOWED)
        .expressionAttributeNames(OrderDdbExpressions.namesForOrderFields())
        .expressionAttributeValues(Map.of(
            OrderDdbTokens.VALUE_REFUNDING, s(OrderStatus.REFUNDING.getCode()),
            OrderDdbTokens.VALUE_SHIPPING, s(OrderStatus.SHIPPING.getCode()),
            OrderDdbTokens.VALUE_COMPLETED, s(OrderStatus.COMPLETED.getCode()),
            OrderDdbTokens.VALUE_PAID, s(OrderStatus.PAID.getCode()),
            OrderDdbTokens.VALUE_CANCEL_CODE, s(command.getReasonCode()),
            OrderDdbTokens.VALUE_NOW, n(now.toEpochMilli()),
            OrderDdbTokens.VALUE_IDEMPOTENCY_KEY, s(command.getIdempotencyKey()),
            OrderDdbTokens.VALUE_INITIAL_VER, n(0L),
            OrderDdbTokens.VALUE_VER_INCREMENT, n(1L)))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();
  }

  private software.amazon.awssdk.services.dynamodb.model.Put refundRequestedOutboxPut(
      Order order,
      PutRefundRequestedOrderOutboxCommand command,
      String outboxId,
      Instant now) {
    return software.amazon.awssdk.services.dynamodb.model.Put.builder()
        .tableName(outboxTable)
        .item(Map.ofEntries(
            Map.entry(OrderDdbSchema.OUTBOX_FIELD_ID, s(outboxId)),
            Map.entry(OrderDdbSchema.OUTBOX_FIELD_ORDER_ID, s(order.getId())),
            Map.entry(OrderDdbSchema.OUTBOX_FIELD_IDEMPOTENCY_KEY, s(command.getIdempotencyKey())),
            Map.entry(OrderDdbSchema.OUTBOX_FIELD_TARGET_TYPE, s(command.getTargetType())),
            Map.entry(OrderDdbSchema.OUTBOX_FIELD_TARGET_ID, s(command.getTargetId())),
            Map.entry(OrderDdbSchema.OUTBOX_FIELD_QTY, n(defaultQuantity(order.getQuantity()))),
            Map.entry(OrderDdbSchema.OUTBOX_FIELD_ORDERED_SUB, s(command.getOrderedSub())),
            Map.entry(OrderDdbSchema.OUTBOX_FIELD_REASON_CODE, s(command.getReasonCode())),
            Map.entry(OrderDdbSchema.OUTBOX_FIELD_TYPE, s(OrderOutboxType.TYPE_REFUND_REQUESTED.getCode())),
            Map.entry(OrderDdbSchema.OUTBOX_FIELD_STATUS, s(OrderOutboxStatus.PENDING.getCode())),
            Map.entry(OrderDdbSchema.OUTBOX_FIELD_RETRY_COUNT, n(0L)),
            Map.entry(OrderDdbSchema.OUTBOX_FIELD_CREATED_AT, n(now.toEpochMilli())),
            Map.entry(OrderDdbSchema.OUTBOX_FIELD_UPDATED_AT, n(now.toEpochMilli()))))
        .conditionExpression(OrderDdbExpressions.CONDITION_ATTRIBUTE_NOT_EXISTS_ID_NAME)
        .expressionAttributeNames(Map.of(OrderDdbTokens.NAME_ID, OrderDdbSchema.OUTBOX_FIELD_ID))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();
  }

  private static String paymentConfirmedOutboxId(PutPaymentConfirmedOrderOutboxCommand command) {
    return OrderDdbSchema.OUTBOX_TYPE_PAYMENT_CONFIRMED
        + OrderDdbSchema.OUTBOX_ID_DELIMITER
        + command.getOrderId()
        + OrderDdbSchema.OUTBOX_ID_DELIMITER
        + command.getPaymentId();
  }

  private static String paymentPendingOutboxId(PutPaymentPaymentPendingOrderOutboxCommand command) {
    return OrderDdbSchema.OUTBOX_TYPE_PAYMENT_PENDING
        + OrderDdbSchema.OUTBOX_ID_DELIMITER
        + command.getOrderId();
  }

  private static String paymentConfirmedPayload(
      PutPaymentConfirmedOrderOutboxCommand command, String outboxId, Instant now) {
    return "{"
        + jsonField(OrderDdbSchema.OUTBOX_FIELD_ID, outboxId) + ","
        + jsonField(OrderDdbSchema.OUTBOX_FIELD_TYPE, OrderDdbSchema.OUTBOX_TYPE_PAYMENT_CONFIRMED) + ","
        + jsonField(OrderDdbSchema.OUTBOX_FIELD_STATUS, OrderDdbSchema.OUTBOX_STATUS_PENDING) + ","
        + jsonField(OrderDdbSchema.OUTBOX_FIELD_NEXT_STATUS, command.getNextStatus()) + ","
        + jsonField(OrderDdbSchema.OUTBOX_FIELD_ORDER_ID, command.getOrderId()) + ","
        + jsonField(OrderDdbSchema.OUTBOX_FIELD_ORDER_TYPE, OrderType.PRODUCT.getCode()) + ","
        + jsonField(OrderDdbSchema.OUTBOX_FIELD_IDEMPOTENCY_KEY, command.getIdempotencyKey()) + ","
        + jsonField(OrderDdbSchema.OUTBOX_FIELD_TARGET_ID, command.getTargetId()) + ","
        + jsonField(OrderDdbSchema.OUTBOX_FIELD_ORDERED_SUB, command.getOrderedSub()) + ","
        + jsonField(OrderDdbSchema.OUTBOX_FIELD_PAYMENT_ID, command.getPaymentId()) + ","
        + jsonField(OrderDdbSchema.OUTBOX_FIELD_PAYMENT_KEY, command.getPaymentKey()) + ","
        + jsonNumberField(OrderDdbSchema.OUTBOX_FIELD_QTY, command.getProductQty()) + ","
        + jsonNumberField(OrderDdbSchema.OUTBOX_FIELD_AMOUNT, command.getAmount()) + ","
        + jsonField(OrderDdbSchema.OUTBOX_FIELD_CURRENCY, command.getCurrency()) + ","
        + jsonNumberField(OrderDdbSchema.OUTBOX_FIELD_CREATED_AT, now.toEpochMilli())
        + "}";
  }

  private static String paymentPendingPayload(
      PutPaymentPaymentPendingOrderOutboxCommand command, String outboxId, Instant now) {
    return "{"
        + jsonField(OrderDdbSchema.OUTBOX_FIELD_ID, outboxId) + ","
        + jsonField(OrderDdbSchema.OUTBOX_FIELD_TYPE, OrderDdbSchema.OUTBOX_TYPE_PAYMENT_PENDING) + ","
        + jsonField(OrderDdbSchema.OUTBOX_FIELD_STATUS, OrderDdbSchema.OUTBOX_STATUS_PENDING) + ","
        + jsonField(OrderDdbSchema.OUTBOX_FIELD_NEXT_STATUS, command.getNextStatus()) + ","
        + jsonField(OrderDdbSchema.OUTBOX_FIELD_ORDER_ID, command.getOrderId()) + ","
        + jsonField(OrderDdbSchema.OUTBOX_FIELD_ORDER_TYPE, command.getOrderType()) + ","
        + jsonField(OrderDdbSchema.OUTBOX_FIELD_TARGET_TYPE, command.getTargetType()) + ","
        + jsonField(OrderDdbSchema.OUTBOX_FIELD_TARGET_ID, command.getTargetId()) + ","
        + jsonField(OrderDdbSchema.OUTBOX_FIELD_IDEMPOTENCY_KEY, command.getIdempotencyKey()) + ","
        + jsonField(OrderDdbSchema.OUTBOX_FIELD_ORDERED_SUB, command.getOrderedSub()) + ","
        + jsonNumberField(OrderDdbSchema.OUTBOX_FIELD_QTY, command.getQuantity()) + ","
        + jsonNumberField(OrderDdbSchema.OUTBOX_FIELD_AMOUNT, command.getAmount()) + ","
        + jsonField(OrderDdbSchema.OUTBOX_FIELD_CURRENCY, command.getCurrency()) + ","
        + jsonField(OrderDdbSchema.FIELD_ITEM_NAME, command.getItemName()) + ","
        + jsonField(OrderDdbSchema.FIELD_ITEM_COVER_IMAGE_KEY, command.getItemCoverImageKey()) + ","
        + jsonNumberField(OrderDdbSchema.OUTBOX_FIELD_CREATED_AT, now.toEpochMilli())
        + "}";
  }

  private static OrderSummary toOrderSummary(Map<String, AttributeValue> item) {
    return OrderSummary.builder()
        .id(stringValue(item, OrderDdbSchema.FIELD_ID))
        .userSub(stringValue(item, OrderDdbSchema.FIELD_USER_SUB))
        .totalCount(intValue(item, OrderDdbSchema.FIELD_TOTAL_COUNT))
        .prepareCount(intValue(item, OrderDdbSchema.FIELD_PREPARE_COUNT))
        .paymentPendingCount(intValue(item, OrderDdbSchema.FIELD_PAYMENT_PENDING_COUNT))
        .paidCount(intValue(item, OrderDdbSchema.FIELD_PAID_COUNT))
        .shippingCount(intValue(item, OrderDdbSchema.FIELD_SHIPPING_COUNT))
        .completedCount(intValue(item, OrderDdbSchema.FIELD_COMPLETED_COUNT))
        .rejectedCount(intValue(item, OrderDdbSchema.FIELD_REJECTED_COUNT))
        .refundingCount(intValue(item, OrderDdbSchema.FIELD_REFUNDING_COUNT))
        .cancelledCount(intValue(item, OrderDdbSchema.FIELD_CANCELLED_COUNT))
        .refundedCount(intValue(item, OrderDdbSchema.FIELD_REFUNDED_COUNT))
        .deletedCount(intValue(item, OrderDdbSchema.FIELD_DELETED_COUNT))
        .createdAt(instantEpochMillisValue(item, OrderDdbSchema.FIELD_CREATED_AT))
        .updatedAt(instantEpochMillisValue(item, OrderDdbSchema.FIELD_UPDATED_AT))
        .build();
  }

  private static AttributeValue s(String value) {
    return AttributeValue.builder().s(value).build();
  }

  private static AttributeValue n(long value) {
    return AttributeValue.builder().n(Long.toString(value)).build();
  }

  private static long defaultQuantity(Long value) {
    return value == null ? 1L : value;
  }

  private static String jsonField(String name, String value) {
    return "\"" + jsonEscape(name) + "\":\"" + jsonEscape(value) + "\"";
  }

  private static String jsonNumberField(String name, long value) {
    return "\"" + jsonEscape(name) + "\":" + value;
  }

  private static String jsonEscape(String value) {
    if (value == null) return OrderDdbSchema.EMPTY;
    return value
        .replace("\\", "\\\\")
        .replace("\"", "\\\"")
        .replace("\n", "\\n")
        .replace("\r", "\\r")
        .replace("\t", "\\t");
  }

  private static OrderHistorySummary toOrderHistorySummary(Map<String, AttributeValue> item) {
    return OrderHistorySummary.builder()
        .id(stringValue(item, OrderDdbSchema.FIELD_ID))
        .orderedSub(stringValue(item, OrderDdbSchema.FIELD_ORDERED_SUB))
        .orderType(OrderType.from(stringValue(item, OrderDdbSchema.FIELD_ORDER_TYPE)))
        .targetId(stringValue(item, OrderDdbSchema.FIELD_TARGET_ID))
        .itemName(stringValue(item, OrderDdbSchema.FIELD_ITEM_NAME))
        .itemCoverImageKey(stringValue(item, OrderDdbSchema.FIELD_ITEM_COVER_IMAGE_KEY))
        .status(OrderStatus.from(stringValue(item, OrderDdbSchema.FIELD_STATUS)))
        .totalPrice(decimalValue(item, OrderDdbSchema.FIELD_TOTAL_PRICE))
        .quantity(longValue(item, OrderDdbSchema.FIELD_QUANTITY))
        .createdAt(instantEpochMillisValue(item, OrderDdbSchema.FIELD_CREATED_AT))
        .paidAt(instantEpochMillisValue(item, OrderDdbSchema.FIELD_PAID_AT))
        .updatedAt(instantEpochMillisValue(item, OrderDdbSchema.FIELD_UPDATED_AT))
        .build();
  }

  private static String stringValue(Map<String, AttributeValue> item, String fieldName) {
    AttributeValue attributeValue = item.get(fieldName);
    if (attributeValue == null || Boolean.TRUE.equals(attributeValue.nul())) {
      return null;
    }
    String value = attributeValue.s();
    return value == null || value.isBlank() ? null : value;
  }

  private static Long longValue(Map<String, AttributeValue> item, String fieldName) {
    AttributeValue attributeValue = item.get(fieldName);
    if (attributeValue == null || attributeValue.n() == null || attributeValue.n().isBlank()) {
      return null;
    }
    return Long.parseLong(attributeValue.n());
  }

  private static int intValue(Map<String, AttributeValue> item, String fieldName) {
    Long value = longValue(item, fieldName);
    return value == null ? 0 : Math.toIntExact(value);
  }

  private static BigDecimal decimalValue(Map<String, AttributeValue> item, String fieldName) {
    AttributeValue attributeValue = item.get(fieldName);
    if (attributeValue == null || attributeValue.n() == null || attributeValue.n().isBlank()) {
      return null;
    }
    return new BigDecimal(attributeValue.n());
  }

  private static Instant instantEpochMillisValue(Map<String, AttributeValue> item, String fieldName) {
    Long epochMillis = longValue(item, fieldName);
    return epochMillis == null ? null : Instant.ofEpochMilli(epochMillis);
  }
}
