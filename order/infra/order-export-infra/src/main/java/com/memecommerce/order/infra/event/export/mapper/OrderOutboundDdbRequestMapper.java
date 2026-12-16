package com.memecommerce.order.infra.event.export.mapper;

import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderHistorySummary;
import com.memecommerce.order.domain.entity.OrderProductDailySummary;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.entity.OrderSummary;
import com.memecommerce.order.domain.entity.OrderType;
import com.memecommerce.order.infra.ddb.constants.OrderDdbExpressions;
import com.memecommerce.order.infra.ddb.constants.OrderDdbTokens;
import com.memecommerce.order.infra.ddb.constants.OrderIndexHint;
import com.memecommerce.order.infra.ddb.outbox.OrderOutboxStatus;
import com.memecommerce.order.infra.ddb.outbox.OrderOutboxType;
import com.memecommerce.order.infra.ddb.schema.OrderDdbSchema;
import com.memecommerce.order.infra.event.export.constants.OrderOutboxOutboundDdbExpressions;
import com.memecommerce.order.infra.event.export.constants.OrderOutboxOutboundDdbTokens;
import com.memecommerce.order.port.export.usecase.command.CompleteRefundOrderCommand;
import com.memecommerce.order.port.export.usecase.command.PatchItemOwnerNicknameCommand;
import com.memecommerce.order.port.export.usecase.command.PutPaymentConfirmedOrderOutboxCommand;
import com.memecommerce.order.port.export.usecase.command.PutPaymentPaymentPendingOrderOutboxCommand;
import com.memecommerce.order.port.export.usecase.command.PutRefundRequestedOrderOutboxCommand;
import java.time.Instant;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.Put;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryRequest;
import software.amazon.awssdk.services.dynamodb.model.ReturnValuesOnConditionCheckFailure;
import software.amazon.awssdk.services.dynamodb.model.Select;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItem;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsRequest;
import software.amazon.awssdk.services.dynamodb.model.Update;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;

/** DynamoDB 요청 구성 전용. IO와 업무 정책을 수행하지 않는다. */
public final class OrderOutboundDdbRequestMapper {
  private OrderOutboundDdbRequestMapper() {}

  public static Update refundCompletedOrderUpdate(
      CompleteRefundOrderCommand command,
      Instant now,
      String configuredOrderTable) {
    return Update.builder()
        .tableName(configuredOrderTable)
        .key(Map.of(OrderDdbSchema.FIELD_ID, s(command.getOrderId())))
        .updateExpression(OrderDdbExpressions.UPDATE_SET_REFUND_DONE)
        .conditionExpression(OrderDdbExpressions.CONDITION_REFUND_MARK_DONE_ORDER_ALLOWED)
        .expressionAttributeNames(
            Map.of(
                OrderDdbTokens.NAME_ID, OrderDdbSchema.FIELD_ID,
                OrderDdbTokens.NAME_ST, OrderDdbSchema.FIELD_STATUS,
                OrderDdbTokens.NAME_IDEMPOTENCY_KEY, OrderDdbSchema.FIELD_IDEMPOTENCY_KEY,
                OrderDdbTokens.NAME_UPDATED_AT, OrderDdbSchema.FIELD_UPDATED_AT,
                OrderDdbTokens.NAME_VER, OrderDdbSchema.FIELD_VER))
        .expressionAttributeValues(
            Map.of(
                OrderDdbTokens.VALUE_REFUNDING, s(OrderStatus.REFUNDING.getCode()),
                OrderDdbTokens.VALUE_REFUNDED, s(OrderStatus.REFUNDED.getCode()),
                OrderDdbTokens.VALUE_IDEMPOTENCY_KEY, s(command.getIdempotencyKey()),
                OrderDdbTokens.VALUE_NOW, n(now.toEpochMilli()),
                OrderDdbTokens.VALUE_INITIAL_VER, n(0L),
                OrderDdbTokens.VALUE_VER_INCREMENT, n(1L)))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();
  }

  public static AttributeValue s(String value) {
    return AttributeValue.builder().s(value).build();
  }

  public static AttributeValue n(long value) {
    return AttributeValue.builder().n(Long.toString(value)).build();
  }

  public static Update refundCompletedHistoryUpdate(
      CompleteRefundOrderCommand command,
      Instant now,
      String configuredOrderTable) {
    return Update.builder()
        .tableName(configuredOrderTable)
        .key(
            Map.of(
                OrderDdbSchema.FIELD_ID, s(OrderHistorySummary.ID_PREFIX + command.getOrderId())))
        .updateExpression(OrderDdbExpressions.UPDATE_REFUND_COMPLETED_HISTORY_UPDATE)
        .conditionExpression(OrderDdbExpressions.CONDITION_ATTRIBUTE_EXISTS_ID_NAME)
        .expressionAttributeNames(
            Map.of(
                OrderDdbTokens.NAME_ID, OrderDdbSchema.FIELD_ID,
                OrderDdbTokens.NAME_STATUS, OrderDdbSchema.FIELD_STATUS,
                OrderDdbTokens.NAME_UPDATED_AT, OrderDdbSchema.FIELD_UPDATED_AT))
        .expressionAttributeValues(
            Map.of(
                OrderDdbTokens.VALUE_REFUNDED, s(OrderStatus.REFUNDED.getCode()),
                OrderDdbTokens.VALUE_NOW, n(now.toEpochMilli())))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();
  }

  public static Update refundCompletedSummaryUpdate(
      Order order,
      Instant now,
      String configuredOrderTable) {
    return Update.builder()
        .tableName(configuredOrderTable)
        .key(Map.of(OrderDdbSchema.FIELD_ID, s(OrderSummary.idOf(order.getOrderedSub()))))
        .updateExpression(
            OrderDdbExpressions.UPDATE_REFUND_COMPLETED_SUMMARY_UPDATE)
        .conditionExpression(OrderDdbExpressions.CONDITION_ATTRIBUTE_EXISTS_ID_NAME)
        .expressionAttributeNames(
            Map.of(
                OrderDdbTokens.NAME_ID, OrderDdbSchema.FIELD_ID,
                OrderDdbTokens.NAME_UPDATED_AT, OrderDdbSchema.FIELD_UPDATED_AT,
                OrderDdbTokens.NAME_REFUNDING_COUNT, OrderDdbSchema.FIELD_REFUNDING_COUNT,
                OrderDdbTokens.NAME_REFUNDED_COUNT, OrderDdbSchema.FIELD_REFUNDED_COUNT))
        .expressionAttributeValues(
            Map.of(
                OrderDdbTokens.VALUE_NOW, n(now.toEpochMilli()),
                OrderDdbTokens.VALUE_MINUS_ONE, n(-1L),
                OrderDdbTokens.VALUE_ONE, n(1L)))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();
  }

  public static Update refundOrderUpdate(
      Order order,
      PutRefundRequestedOrderOutboxCommand command,
      Instant now,
      String configuredOrderTable) {
    return Update.builder()
        .tableName(configuredOrderTable)
        .key(Map.of(OrderDdbSchema.FIELD_ID, s(order.getId())))
        .updateExpression(OrderDdbExpressions.UPDATE_SET_REFUND_SYNC)
        .conditionExpression(OrderDdbExpressions.CONDITION_REFUND_SYNC_ORDER_ALLOWED)
        .expressionAttributeNames(OrderDdbExpressions.namesForOrderFields())
        .expressionAttributeValues(
            Map.of(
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

  public static Put refundRequestedOutboxPut(
      Order order,
      PutRefundRequestedOrderOutboxCommand command,
      String outboxId,
      Instant now,
      String configuredOutboxTable) {
    return Put.builder()
        .tableName(configuredOutboxTable)
        .item(
            Map.ofEntries(
                Map.entry(OrderDdbSchema.OUTBOX_FIELD_ID, s(outboxId)),
                Map.entry(OrderDdbSchema.OUTBOX_FIELD_ORDER_ID, s(order.getId())),
                Map.entry(
                    OrderDdbSchema.OUTBOX_FIELD_IDEMPOTENCY_KEY, s(command.getIdempotencyKey())),
                Map.entry(OrderDdbSchema.OUTBOX_FIELD_TARGET_TYPE, s(command.getTargetType())),
                Map.entry(OrderDdbSchema.OUTBOX_FIELD_TARGET_ID, s(command.getTargetId())),
                Map.entry(OrderDdbSchema.OUTBOX_FIELD_QTY, n(defaultQuantity(order.getQuantity()))),
                Map.entry(OrderDdbSchema.OUTBOX_FIELD_ORDERED_SUB, s(command.getOrderedSub())),
                Map.entry(OrderDdbSchema.OUTBOX_FIELD_REASON_CODE, s(command.getReasonCode())),
                Map.entry(
                    OrderDdbSchema.OUTBOX_FIELD_TYPE,
                    s(OrderOutboxType.TYPE_REFUND_REQUESTED.getCode())),
                Map.entry(
                    OrderDdbSchema.OUTBOX_FIELD_STATUS, s(OrderOutboxStatus.PENDING.getCode())),
                Map.entry(OrderDdbSchema.OUTBOX_FIELD_RETRY_COUNT, n(0L)),
                Map.entry(OrderDdbSchema.OUTBOX_FIELD_CREATED_AT, n(now.toEpochMilli())),
                Map.entry(OrderDdbSchema.OUTBOX_FIELD_UPDATED_AT, n(now.toEpochMilli()))))
        .conditionExpression(OrderDdbExpressions.CONDITION_ATTRIBUTE_NOT_EXISTS_ID_NAME)
        .expressionAttributeNames(Map.of(OrderDdbTokens.NAME_ID, OrderDdbSchema.OUTBOX_FIELD_ID))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();
  }

  public static long defaultQuantity(Long value) {
    return value == null ? 1L : value;
  }

  public static PutItemRequest buildPutOutboxRequestedPutItem(
      String configuredOutboxTable,
      PutPaymentConfirmedOrderOutboxCommand command,
      Instant now) {
    return PutItemRequest.builder()
            .tableName(configuredOutboxTable)
            .item(paymentConfirmedOutboxItem(command, now))
            .conditionExpression(
                OrderOutboxOutboundDdbExpressions.CONDITION_ATTRIBUTE_NOT_EXISTS_ID_NAME)
            .expressionAttributeNames(
                Map.of(OrderOutboxOutboundDdbTokens.NAME_ID, OrderDdbSchema.OUTBOX_FIELD_ID))
            .build();
  }

  public static PutItemRequest buildPutPaymentPendingOutboxPutItem(
      String configuredOutboxTable,
      PutPaymentPaymentPendingOrderOutboxCommand command,
      Instant now) {
    return PutItemRequest.builder()
            .tableName(configuredOutboxTable)
            .item(paymentPendingOutboxItem(command, now))
            .conditionExpression(
                OrderOutboxOutboundDdbExpressions.CONDITION_ATTRIBUTE_NOT_EXISTS_ID_NAME)
            .expressionAttributeNames(
                Map.of(OrderOutboxOutboundDdbTokens.NAME_ID, OrderDdbSchema.OUTBOX_FIELD_ID))
            .build();
  }

  public static TransactWriteItemsRequest buildPutRefundRequestedOutboxTransactWriteItems(
      String configuredOrderTable,
      Order order,
      PutRefundRequestedOrderOutboxCommand command,
      Instant now,
      String configuredOutboxTable,
      String outboxId) {
    return TransactWriteItemsRequest.builder()
              .transactItems(
                  TransactWriteItem.builder()
                      .update(refundOrderUpdate(order, command, now, configuredOrderTable))
                      .build(),
                  TransactWriteItem.builder()
                      .put(refundRequestedOutboxPut(order, command, outboxId, now, configuredOutboxTable))
                      .build())
              .build();
  }

  public static GetItemRequest buildFindByIdGetItem(String configuredOrderTable, String id) {
    return GetItemRequest.builder()
                    .tableName(configuredOrderTable)
                    .key(Map.of(OrderDdbSchema.FIELD_ID, AttributeValue.fromS(id)))
                    .build();
  }

  public static TransactWriteItemsRequest buildCompleteRefundTransactWriteItems(
      String configuredOrderTable,
      CompleteRefundOrderCommand command,
      Instant now,
      Order before) {
    return TransactWriteItemsRequest.builder()
              .transactItems(
                  TransactWriteItem.builder()
                      .update(refundCompletedOrderUpdate(command, now, configuredOrderTable))
                      .build(),
                  TransactWriteItem.builder()
                      .update(refundCompletedHistoryUpdate(command, now, configuredOrderTable))
                      .build(),
                  TransactWriteItem.builder()
                      .update(refundCompletedSummaryUpdate(before, now, configuredOrderTable))
                      .build())
              .build();
  }

  public static QueryRequest buildPatchItemOwnerNicknameQuery(
      String orderTable,
      PatchItemOwnerNicknameCommand command,
      Map<String, AttributeValue> lastEvaluatedKey) {
    QueryRequest.Builder request =
          QueryRequest.builder()
              .tableName(orderTable)
              .indexName(OrderIndexHint.ITEM_OWNER_SUB_INDEX)
              .keyConditionExpression(OrderDdbExpressions.KEY_CONDITION_ITEM_OWNER_SUB)
              .expressionAttributeNames(
                  Map.of(OrderDdbTokens.NAME_ITEM_OWNER_SUB, OrderDdbSchema.FIELD_ITEM_OWNER_SUB))
              .expressionAttributeValues(
                  Map.of(
                      OrderDdbTokens.VALUE_ITEM_OWNER_SUB,
                      AttributeValue.fromS(command.getItemOwnerSub())));

      if (lastEvaluatedKey != null && !lastEvaluatedKey.isEmpty()) {
        request.exclusiveStartKey(lastEvaluatedKey);
      }
    return request.build();
  }

  public static UpdateItemRequest buildUpdateItemOwnerNicknameUpdateItem(
      String configuredOrderTable,
      String orderId,
      String itemOwnerNickname,
      Instant now) {
    return UpdateItemRequest.builder()
            .tableName(configuredOrderTable)
            .key(Map.of(OrderDdbSchema.FIELD_ID, AttributeValue.fromS(orderId)))
            .conditionExpression(OrderDdbExpressions.CONDITION_ATTRIBUTE_EXISTS_ID_NAME)
            .updateExpression(
                OrderDdbExpressions.UPDATE_UPDATE_ITEM_OWNER_NICKNAME)
            .expressionAttributeNames(
                Map.of(
                    OrderDdbTokens.NAME_ID, OrderDdbSchema.FIELD_ID,
                    OrderDdbTokens.NAME_ITEM_OWNER_NICKNAME,
                        OrderDdbSchema.FIELD_ITEM_OWNER_NICKNAME,
                    OrderDdbTokens.NAME_UPDATED_AT, OrderDdbSchema.FIELD_UPDATED_AT))
            .expressionAttributeValues(
                Map.of(
                    OrderDdbTokens.VALUE_ITEM_OWNER_NICKNAME,
                        AttributeValue.fromS(itemOwnerNickname),
                    OrderDdbTokens.VALUE_UPDATED_AT,
                        AttributeValue.fromN(Long.toString(now.toEpochMilli()))))
            .build();
  }

  public static QueryRequest buildHasPurchasedCatalogItemQuery(
      String orderTable,
      String orderedSub,
      String targetItemId,
      String currentOrderId,
      Map<String, AttributeValue> exclusiveStartKey) {
    QueryRequest.Builder request =
          QueryRequest.builder()
              .tableName(orderTable)
              .indexName(OrderIndexHint.ORDERED_SUB_TARGET_ID_INDEX)
              .keyConditionExpression(OrderDdbExpressions.CONDITION_HAS_PURCHASED_CATALOG_ITEM)
              .filterExpression(
                  OrderDdbExpressions.CONDITION_HAS_PURCHASED_CATALOG_ITEM_2
                      + OrderDdbExpressions.CONDITION_HAS_PURCHASED_CATALOG_ITEM_3)
              .expressionAttributeNames(
                  Map.of(
                      OrderDdbTokens.NAME_ORDERED_SUB, OrderDdbSchema.FIELD_ORDERED_SUB,
                      OrderDdbTokens.NAME_TARGET_ID, OrderDdbSchema.FIELD_TARGET_ID,
                      OrderDdbTokens.NAME_ID, OrderDdbSchema.FIELD_ID,
                      OrderDdbTokens.NAME_STATUS, OrderDdbSchema.FIELD_STATUS))
              .expressionAttributeValues(
                  Map.of(
                      OrderDdbTokens.VALUE_ORDERED_SUB, AttributeValue.fromS(orderedSub),
                      OrderDdbTokens.VALUE_TARGET_ID, AttributeValue.fromS(targetItemId),
                      OrderDdbTokens.VALUE_CURRENT_ORDER_ID, AttributeValue.fromS(currentOrderId),
                      OrderDdbTokens.VALUE_PAID, AttributeValue.fromS(OrderStatus.PAID.getCode()),
                      OrderDdbTokens.VALUE_SHIPPING, AttributeValue.fromS(OrderStatus.SHIPPING.getCode()),
                      OrderDdbTokens.VALUE_COMPLETED, AttributeValue.fromS(OrderStatus.COMPLETED.getCode()),
                      OrderDdbTokens.VALUE_CONFIRMED, AttributeValue.fromS(OrderStatus.CONFIRMED.getCode())))
              .select(Select.COUNT)
              .limit(1);

      if (exclusiveStartKey != null && !exclusiveStartKey.isEmpty()) {
        request.exclusiveStartKey(exclusiveStartKey);
      }
    return request.build();
  }

  public static QueryRequest buildFindLatestPaidByTargetQuery(
      String orderTable,
      String targetId,
      String targetType,
      Map<String, AttributeValue> exclusiveStartKey) {
    QueryRequest.Builder request =
          QueryRequest.builder()
              .tableName(orderTable)
              .indexName(OrderIndexHint.TARGET_ID_PAID_AT_INDEX)
              .keyConditionExpression(OrderDdbExpressions.CONDITION_FIND_LATEST_PAID_BY_TARGET)
              .filterExpression(
                  OrderDdbExpressions.CONDITION_FIND_LATEST_PAID_BY_TARGET_2
                      + OrderDdbExpressions.CONDITION_FIND_LATEST_PAID_BY_TARGET_3)
              .expressionAttributeNames(
                  Map.of(
                      OrderDdbTokens.NAME_TARGET_ID, OrderDdbSchema.FIELD_TARGET_ID,
                      OrderDdbTokens.NAME_ORDER_TYPE, OrderDdbSchema.FIELD_ORDER_TYPE,
                      OrderDdbTokens.NAME_STATUS, OrderDdbSchema.FIELD_STATUS))
              .expressionAttributeValues(
                  Map.of(
                      OrderDdbTokens.VALUE_TARGET_ID, AttributeValue.fromS(targetId),
                      OrderDdbTokens.VALUE_ORDER_TYPE, AttributeValue.fromS(targetType),
                      OrderDdbTokens.VALUE_PAID, AttributeValue.fromS(OrderStatus.PAID.getCode()),
                      OrderDdbTokens.VALUE_SHIPPING, AttributeValue.fromS(OrderStatus.SHIPPING.getCode()),
                      OrderDdbTokens.VALUE_COMPLETED, AttributeValue.fromS(OrderStatus.COMPLETED.getCode()),
                      OrderDdbTokens.VALUE_REFUNDING, AttributeValue.fromS(OrderStatus.REFUNDING.getCode()),
                      OrderDdbTokens.VALUE_REFUNDED, AttributeValue.fromS(OrderStatus.REFUNDED.getCode())))
              .scanIndexForward(false)
              .limit(10);

      if (exclusiveStartKey != null && !exclusiveStartKey.isEmpty()) {
        request.exclusiveStartKey(exclusiveStartKey);
      }
    return request.build();
  }

  public static QueryRequest buildCountPaidByTargetIdUntilQuery(
      String orderTable,
      String targetId,
      Instant paidUntil,
      Map<String, AttributeValue> exclusiveStartKey) {
    QueryRequest.Builder request =
          QueryRequest.builder()
              .tableName(orderTable)
              .indexName(OrderIndexHint.TARGET_ID_PAID_AT_INDEX)
              .keyConditionExpression(OrderDdbExpressions.CONDITION_COUNT_PAID_BY_TARGET_ID_UNTIL)
              .expressionAttributeValues(
                  Map.of(
                      OrderDdbTokens.VALUE_TARGET_ID, AttributeValue.fromS(targetId),
                      OrderDdbTokens.VALUE_PAID_UNTIL, AttributeValue.fromN(Long.toString(paidUntil.toEpochMilli()))))
              .select(Select.COUNT);

      if (exclusiveStartKey != null && !exclusiveStartKey.isEmpty()) {
        request.exclusiveStartKey(exclusiveStartKey);
      }
    return request.build();
  }

  public static GetItemRequest buildCountPaidByTargetIdOnDateGetItem(
      String configuredOrderTable,
      String targetId,
      LocalDate aggregationDate) {
    return GetItemRequest.builder()
                    .tableName(configuredOrderTable)
                    .key(
                        Map.of(
                            OrderDdbSchema.FIELD_ID,
                            AttributeValue.fromS(
                                OrderProductDailySummary.idOf(
                                    targetId, aggregationDate.toString()))))
                    .consistentRead(true)
                    .build();
  }

  public static GetItemRequest buildFindSummaryBySubGetItem(String configuredOrderTable, String sub) {
    return GetItemRequest.builder()
                    .tableName(configuredOrderTable)
                    .key(
                        Map.of(
                            OrderDdbSchema.FIELD_ID, AttributeValue.fromS(OrderSummary.idOf(sub))))
                    .consistentRead(true)
                    .build();
  }

  public static QueryRequest buildFindRecentHistorySummariesBySubQuery(
      String orderTable,
      String sub,
      int limit,
      Map<String, AttributeValue> exclusiveStartKey) {
    QueryRequest.Builder queryBuilder =
          QueryRequest.builder()
              .tableName(orderTable)
              .indexName(OrderIndexHint.ORDERED_SUB_CREATED_AT_INDEX)
              .keyConditionExpression(OrderDdbExpressions.KEY_CONDITION_ORDERED_SUB)
              .filterExpression(OrderDdbExpressions.CONDITION_FIND_RECENT_HISTORY_SUMMARIES_BY_SUB + OrderDdbTokens.NAME_ID + OrderDdbExpressions.CONDITION_FIND_RECENT_HISTORY_SUMMARIES_BY_SUB_2)
              .expressionAttributeNames(Map.of(OrderDdbTokens.NAME_ID, OrderDdbSchema.FIELD_ID))
              .expressionAttributeValues(
                  Map.of(
                      OrderDdbTokens.VALUE_ORDERED_SUB,
                      AttributeValue.fromS(sub),
                      OrderDdbTokens.VALUE_HISTORY_PREFIX,
                      AttributeValue.fromS(OrderHistorySummary.ID_PREFIX)))
              .scanIndexForward(false)
              .limit(Math.max(limit * 2, 10));

      if (exclusiveStartKey != null && !exclusiveStartKey.isEmpty()) {
        queryBuilder.exclusiveStartKey(exclusiveStartKey);
      }
    return queryBuilder.build();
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
    item.put(
        OrderDdbSchema.OUTBOX_FIELD_PAYLOAD, s(paymentConfirmedPayload(command, outboxId, now)));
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
        + jsonField(OrderDdbSchema.OUTBOX_FIELD_ID, outboxId)
        + ","
        + jsonField(OrderDdbSchema.OUTBOX_FIELD_TYPE, OrderDdbSchema.OUTBOX_TYPE_PAYMENT_CONFIRMED)
        + ","
        + jsonField(OrderDdbSchema.OUTBOX_FIELD_STATUS, OrderDdbSchema.OUTBOX_STATUS_PENDING)
        + ","
        + jsonField(OrderDdbSchema.OUTBOX_FIELD_NEXT_STATUS, command.getNextStatus())
        + ","
        + jsonField(OrderDdbSchema.OUTBOX_FIELD_ORDER_ID, command.getOrderId())
        + ","
        + jsonField(OrderDdbSchema.OUTBOX_FIELD_ORDER_TYPE, OrderType.PRODUCT.getCode())
        + ","
        + jsonField(OrderDdbSchema.OUTBOX_FIELD_IDEMPOTENCY_KEY, command.getIdempotencyKey())
        + ","
        + jsonField(OrderDdbSchema.OUTBOX_FIELD_TARGET_ID, command.getTargetId())
        + ","
        + jsonField(OrderDdbSchema.OUTBOX_FIELD_ORDERED_SUB, command.getOrderedSub())
        + ","
        + jsonField(OrderDdbSchema.OUTBOX_FIELD_PAYMENT_ID, command.getPaymentId())
        + ","
        + jsonField(OrderDdbSchema.OUTBOX_FIELD_PAYMENT_KEY, command.getPaymentKey())
        + ","
        + jsonNumberField(OrderDdbSchema.OUTBOX_FIELD_QTY, command.getProductQty())
        + ","
        + jsonNumberField(OrderDdbSchema.OUTBOX_FIELD_AMOUNT, command.getAmount())
        + ","
        + jsonField(OrderDdbSchema.OUTBOX_FIELD_CURRENCY, command.getCurrency())
        + ","
        + jsonNumberField(OrderDdbSchema.OUTBOX_FIELD_CREATED_AT, now.toEpochMilli())
        + "}";
  }

  private static String paymentPendingPayload(
      PutPaymentPaymentPendingOrderOutboxCommand command, String outboxId, Instant now) {
    return "{"
        + jsonField(OrderDdbSchema.OUTBOX_FIELD_ID, outboxId)
        + ","
        + jsonField(OrderDdbSchema.OUTBOX_FIELD_TYPE, OrderDdbSchema.OUTBOX_TYPE_PAYMENT_PENDING)
        + ","
        + jsonField(OrderDdbSchema.OUTBOX_FIELD_STATUS, OrderDdbSchema.OUTBOX_STATUS_PENDING)
        + ","
        + jsonField(OrderDdbSchema.OUTBOX_FIELD_NEXT_STATUS, command.getNextStatus())
        + ","
        + jsonField(OrderDdbSchema.OUTBOX_FIELD_ORDER_ID, command.getOrderId())
        + ","
        + jsonField(OrderDdbSchema.OUTBOX_FIELD_ORDER_TYPE, command.getOrderType())
        + ","
        + jsonField(OrderDdbSchema.OUTBOX_FIELD_TARGET_TYPE, command.getTargetType())
        + ","
        + jsonField(OrderDdbSchema.OUTBOX_FIELD_TARGET_ID, command.getTargetId())
        + ","
        + jsonField(OrderDdbSchema.OUTBOX_FIELD_IDEMPOTENCY_KEY, command.getIdempotencyKey())
        + ","
        + jsonField(OrderDdbSchema.OUTBOX_FIELD_ORDERED_SUB, command.getOrderedSub())
        + ","
        + jsonNumberField(OrderDdbSchema.OUTBOX_FIELD_QTY, command.getQuantity())
        + ","
        + jsonNumberField(OrderDdbSchema.OUTBOX_FIELD_AMOUNT, command.getAmount())
        + ","
        + jsonField(OrderDdbSchema.OUTBOX_FIELD_CURRENCY, command.getCurrency())
        + ","
        + jsonField(OrderDdbSchema.FIELD_ITEM_NAME, command.getItemName())
        + ","
        + jsonField(OrderDdbSchema.FIELD_ITEM_COVER_IMAGE_KEY, command.getItemCoverImageKey())
        + ","
        + jsonNumberField(OrderDdbSchema.OUTBOX_FIELD_CREATED_AT, now.toEpochMilli())
        + "}";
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
}
