package com.memecommerce.order.infra.mapper;

import com.memecommerce.order.domain.entity.OrderHistorySummary;
import com.memecommerce.order.domain.entity.OrderProductDailySummary;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.entity.OrderSummary;
import com.memecommerce.order.infra.ddb.constants.OrderDdbExpressions;
import com.memecommerce.order.infra.ddb.constants.OrderDdbTokens;
import com.memecommerce.order.infra.ddb.schema.OrderDdbSchema;
import com.memecommerce.order.port.usecase.txn.command.DraftPrepareCommand;
import com.memecommerce.order.port.usecase.txn.command.PatchTxnCommand;
import com.memecommerce.order.port.usecase.txn.command.PrepareOutboxCommand;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.Put;
import software.amazon.awssdk.services.dynamodb.model.ReturnValuesOnConditionCheckFailure;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItem;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsRequest;
import software.amazon.awssdk.services.dynamodb.model.Update;
import static com.memecommerce.order.infra.ddb.supoort.OrderTxnDdbSupport.isIdempotentPutConflict;
import static com.memecommerce.order.infra.ddb.supoort.OrderTxnDdbSupport.s;
import static com.memecommerce.order.infra.mapper.OrderTxnItemMapper.orderItemForPrepare;
import static com.memecommerce.order.infra.mapper.OrderTxnItemMapper.prepareOutboxItem;
import static com.memecommerce.order.infra.mapper.OrderTxnItemMapper.toPatchTxnResult;

/** DynamoDB 요청 구성 전용. IO와 업무 정책을 수행하지 않는다. */
public final class OrderTxnDdbRequestMapper {
  private OrderTxnDdbRequestMapper() {}

  public static TransactWriteItemsRequest buildPrepareNewTransactWriteItems(
      String configuredOrderTable,
      DraftPrepareCommand cmd,
      Instant now) {
    return TransactWriteItemsRequest.builder()
              .transactItems(
                  TransactWriteItem.builder()
                      .put(OrderTxnDdbRequestMapper.buildPrepareOrderPut(configuredOrderTable, cmd, now))
                      .build(),
                  TransactWriteItem.builder()
                      .put(
                          OrderTxnDdbRequestMapper.buildPrepareOrderHistorySummaryPut(
                              configuredOrderTable, cmd, now))
                      .build(),
                  TransactWriteItem.builder()
                      .update(
                          OrderTxnDdbRequestMapper.buildCreateOrderSummaryUpdate(
                              configuredOrderTable,
                              cmd,
                              now))
                      .build())
              .build();
  }

  public static TransactWriteItemsRequest buildPrepareOverwriteTransactWriteItems(
      Update cancelOld,
      Put putNew,
      String configuredOrderTable,
      DraftPrepareCommand cmd,
      Instant now) {
    return TransactWriteItemsRequest.builder()
              .transactItems(
                  TransactWriteItem.builder().update(cancelOld).build(),
                  TransactWriteItem.builder().put(putNew).build(),
                  TransactWriteItem.builder()
                      .put(
                          OrderTxnDdbRequestMapper.buildPrepareOrderHistorySummaryPut(
                              configuredOrderTable, cmd, now))
                      .build(),
                  TransactWriteItem.builder()
                      .update(
                          OrderTxnDdbRequestMapper.buildCreateOrderSummaryUpdate(
                              configuredOrderTable,
                              cmd,
                              now))
                      .build())
              .build();
  }

  public static TransactWriteItemsRequest buildPutPrepareOutboxRequestedTransactWriteItems(Put put) {
    return TransactWriteItemsRequest.builder()
              .transactItems(TransactWriteItem.builder().put(put).build())
              .build();
  }

  private static final ZoneId AGGREGATION_ZONE = ZoneId.of("Asia/Seoul");
  private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ISO_LOCAL_DATE;

  public static Put buildPrepareOrderPut(
      String orderTable, DraftPrepareCommand command, Instant now) {
    return Put.builder()
        .tableName(orderTable)
        .item(orderItemForPrepare(command, now))
        .conditionExpression(OrderDdbExpressions.CONDITION_ATTRIBUTE_NOT_EXISTS_PK)
        .expressionAttributeNames(Map.of(OrderDdbTokens.NAME_PK, OrderDdbSchema.FIELD_ID))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();
  }

  public static Put buildPrepareOrderHistorySummaryPut(
      String orderTable, DraftPrepareCommand command, Instant now) {
    Map<String, AttributeValue> item = new HashMap<>();
    item.put(OrderDdbSchema.FIELD_ID, s(historySummaryId(command.getCurrentOrderId())));
    item.put(OrderDdbSchema.FIELD_ORDERED_SUB, s(command.getOrderedSub()));
    item.put(OrderDdbSchema.FIELD_ORDER_TYPE, s(command.getOrderType().getCode()));
    item.put(OrderDdbSchema.FIELD_TARGET_ID, s(command.getTargetId()));
    item.put(OrderDdbSchema.FIELD_ITEM_NAME, nullableString(command.getItemName()));
    item.put(
        OrderDdbSchema.FIELD_ITEM_COVER_IMAGE_KEY, nullableString(command.getItemCoverImageKey()));
    item.put(OrderDdbSchema.FIELD_STATUS, s(OrderStatus.PAYMENT_PENDING.getCode()));
    item.put(OrderDdbSchema.FIELD_TOTAL_PRICE, n(command.getAmount()));
    item.put(OrderDdbSchema.FIELD_QUANTITY, n(command.getQuantity()));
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

  public static Update buildCreateOrderSummaryUpdate(
      String orderTable, DraftPrepareCommand command, Instant now) {
    Map<String, AttributeValue> values = new HashMap<>();
    values.put(OrderDdbTokens.VALUE_SUB, s(command.getOrderedSub()));
    values.put(OrderDdbTokens.VALUE_NOW, n(now.toEpochMilli()));
    values.put(OrderDdbTokens.VALUE_INITIAL_VER, n(0L));
    values.put(OrderDdbTokens.VALUE_VER_INCREMENT, n(1L));

    return Update.builder()
        .tableName(orderTable)
        .key(Map.of(OrderDdbSchema.FIELD_ID, s(OrderSummary.idOf(command.getOrderedSub()))))
        .updateExpression(updateCreateOrderSummary(OrderDdbSchema.FIELD_PAYMENT_PENDING_COUNT))
        .expressionAttributeNames(
            namesForOrderSummaryFields(OrderDdbSchema.FIELD_PAYMENT_PENDING_COUNT))
        .expressionAttributeValues(values)
        .build();
  }

  public static Update buildTouchOrderSummaryUpdate(
      String orderTable, String orderedSub, Instant now) {
    return Update.builder()
        .tableName(orderTable)
        .key(Map.of(OrderDdbSchema.FIELD_ID, s(OrderSummary.idOf(orderedSub))))
        .updateExpression(
            OrderDdbExpressions.UPDATE_SET_PREFIX + OrderDdbTokens.NAME_UPDATED_AT + OrderDdbExpressions.OP_EQUALS + OrderDdbTokens.VALUE_NOW)
        .expressionAttributeNames(
            Map.of(OrderDdbTokens.NAME_UPDATED_AT, OrderDdbSchema.FIELD_UPDATED_AT))
        .expressionAttributeValues(Map.of(OrderDdbTokens.VALUE_NOW, n(now.toEpochMilli())))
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
        .updateExpression(
            updateOrderSummaryStatusTransition(
                fromStatusCountName != null, toStatusCountName != null))
        .expressionAttributeNames(
            namesForOrderSummaryStatusTransition(fromStatusCountName, toStatusCountName))
        .expressionAttributeValues(values)
        .build();
  }

  public static Update buildMarkPaidIfAwaitingPaymentUpdate(
      String orderTable, String orderId, Instant now) {
    return buildMarkStatusIfAwaitingPaymentUpdate(orderTable, orderId, OrderStatus.PAID, now);
  }

  public static Update buildMarkStatusIfAwaitingPaymentUpdate(
      String orderTable, String orderId, OrderStatus targetStatus, Instant now) {
    return Update.builder()
        .tableName(orderTable)
        .key(Map.of(OrderDdbSchema.FIELD_ID, s(orderId)))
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
                OrderDdbTokens.VALUE_PAID, s(targetStatus.getCode()),
                OrderDdbTokens.VALUE_PREPARE, s(OrderStatus.PREPARE.getCode()),
                OrderDdbTokens.VALUE_PAYMENT_PENDING, s(OrderStatus.PAYMENT_PENDING.getCode()),
                OrderDdbTokens.VALUE_PAID_AT, n(now.toEpochMilli()),
                OrderDdbTokens.VALUE_UPDATED_AT, n(now.toEpochMilli()),
                OrderDdbTokens.VALUE_VER_INCREMENT, n(1L)))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();
  }

  public static Update buildMarkOrderHistorySummaryStatusUpdate(
      String orderTable, String orderId, OrderStatus targetStatus, Instant now) {
    return Update.builder()
        .tableName(orderTable)
        .key(Map.of(OrderDdbSchema.FIELD_ID, s(historySummaryId(orderId))))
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
                OrderDdbTokens.VALUE_PAID, s(targetStatus.getCode()),
                OrderDdbTokens.VALUE_PAID_AT, n(now.toEpochMilli()),
                OrderDdbTokens.VALUE_UPDATED_AT, n(now.toEpochMilli())))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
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
        .key(
            Map.of(
                OrderDdbSchema.FIELD_ID,
                s(OrderProductDailySummary.idOf(productId, aggregationDate))))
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

  public static Update buildPrepareReuseUpdate(
      String orderTable, DraftPrepareCommand command, Instant now) {
    return Update.builder()
        .tableName(orderTable)
        .key(Map.of(OrderDdbSchema.FIELD_ID, s(command.getCurrentOrderId())))
        .updateExpression(OrderDdbExpressions.UPDATE_SET_PREPARE_REUSE)
        .conditionExpression(OrderDdbExpressions.CONDITION_PREPARE_REUSE_ALLOWED)
        .expressionAttributeNames(
            withVersionName(
                Map.of(
                    OrderDdbTokens.NAME_ID, OrderDdbSchema.FIELD_ID,
                    OrderDdbTokens.NAME_ST, OrderDdbSchema.FIELD_STATUS,
                    OrderDdbTokens.NAME_IDEMPOTENCY_KEY, OrderDdbSchema.FIELD_IDEMPOTENCY_KEY,
                    OrderDdbTokens.NAME_RECIPIENT_NAME, OrderDdbSchema.FIELD_RECIPIENT_NAME,
                    OrderDdbTokens.NAME_RECIPIENT_PHONE,
                        OrderDdbSchema.FIELD_RECIPIENT_PHONE_NUMBER,
                    OrderDdbTokens.NAME_RECIPIENT_ADDRESS, OrderDdbSchema.FIELD_RECIPIENT_ADDRESS,
                    OrderDdbTokens.NAME_SHIPPING_MEMO, OrderDdbSchema.FIELD_SHIPPING_MEMO,
                    OrderDdbTokens.NAME_UPDATED_AT, OrderDdbSchema.FIELD_UPDATED_AT)))
        .expressionAttributeValues(
            withVersionValues(
                Map.of(
                    OrderDdbTokens.VALUE_PAYMENT_PENDING,
                    s(OrderStatus.PAYMENT_PENDING.getCode()),
                    OrderDdbTokens.VALUE_IDEMPOTENCY_KEY,
                    s(command.getIdempotencyKey()),
                    OrderDdbTokens.VALUE_RECIPIENT_NAME,
                    s(command.getRecipientName()),
                    OrderDdbTokens.VALUE_RECIPIENT_PHONE,
                    s(command.getRecipientPhoneNumber()),
                    OrderDdbTokens.VALUE_RECIPIENT_ADDRESS,
                    s(command.getRecipientAddress()),
                    OrderDdbTokens.VALUE_SHIPPING_MEMO,
                    s(
                        command.getShippingMemo() == null
                            ? OrderDdbSchema.EMPTY
                            : command.getShippingMemo()),
                    OrderDdbTokens.VALUE_NOW,
                    n(now.toEpochMilli()))))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();
  }

  public static Update buildPatchPaymentUpdate(
      String orderTable, PatchTxnCommand command, Instant now) {
    Map<String, AttributeValue> rawValues = new HashMap<>();
    rawValues.put(OrderDdbTokens.VALUE_SUB, s(command.getOrderedSub()));
    rawValues.put(OrderDdbTokens.VALUE_IDEMPOTENCY_KEY, s(command.getIdempotencyKey()));
    rawValues.put(OrderDdbTokens.VALUE_TARGET_ID, s(command.getTargetId()));
    rawValues.put(OrderDdbTokens.VALUE_PAYMENT_PENDING, s(OrderStatus.PAYMENT_PENDING.getCode()));
    rawValues.put(OrderDdbTokens.VALUE_PREPARE, s(OrderStatus.PREPARE.getCode()));
    rawValues.put(OrderDdbTokens.VALUE_QUANTITY, n(command.getQuantity()));
    rawValues.put(OrderDdbTokens.VALUE_PAYMENT_KEY, s(command.getPaymentKey()));
    rawValues.put(
        OrderDdbTokens.VALUE_PAYMENT_PROVIDER,
        s(
            command.getPaymentProvider() == null
                ? OrderDdbSchema.EMPTY
                : command.getPaymentProvider()));
    rawValues.put(
        OrderDdbTokens.VALUE_PAYMENT_METHOD,
        s(command.getPaymentMethod() == null ? OrderDdbSchema.EMPTY : command.getPaymentMethod()));
    rawValues.put(OrderDdbTokens.VALUE_AMOUNT, n(command.getAmount()));
    rawValues.put(
        OrderDdbTokens.VALUE_CURRENCY,
        s(command.getCurrency() == null ? OrderDdbSchema.EMPTY : command.getCurrency()));
    rawValues.put(OrderDdbTokens.VALUE_NOW, n(now.toEpochMilli()));
    Map<String, AttributeValue> values = withVersionValues(rawValues);
    if (command.getExpectedVer() != null) {
      values.put(OrderDdbTokens.VALUE_EXPECTED_VER, n(command.getExpectedVer()));
    }

    String condition =
        command.getExpectedVer() == null
            ? OrderDdbExpressions.CONDITION_PATCH_ALLOWED
            : OrderDdbExpressions.CONDITION_PATCH_ALLOWED
                + OrderDdbExpressions.OP_AND
                + OrderDdbExpressions.CONDITION_VERSION_MATCH;

    return Update.builder()
        .tableName(orderTable)
        .key(Map.of(OrderDdbSchema.FIELD_ID, s(command.getOrderId())))
        .updateExpression(OrderDdbExpressions.UPDATE_SET_PATCH_PAYMENT)
        .conditionExpression(condition)
        .expressionAttributeNames(
            withVersionName(
                namesOfOrder(
                    OrderDdbSchema.FIELD_ID,
                    OrderDdbSchema.FIELD_STATUS,
                    OrderDdbSchema.FIELD_ORDERED_SUB,
                    OrderDdbSchema.FIELD_IDEMPOTENCY_KEY,
                    OrderDdbSchema.FIELD_TARGET_ID,
                    OrderDdbSchema.FIELD_QUANTITY,
                    OrderDdbSchema.FIELD_PAYMENT_KEY,
                    OrderDdbSchema.FIELD_PAYMENT_PROVIDER,
                    OrderDdbSchema.FIELD_PAYMENT_METHOD,
                    OrderDdbSchema.FIELD_AMOUNT,
                    OrderDdbSchema.FIELD_CURRENCY,
                    OrderDdbSchema.FIELD_UPDATED_AT)))
        .expressionAttributeValues(values)
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();
  }

  public static Update buildPrepareOverwriteCancelUpdate(
      String orderTable, DraftPrepareCommand command, Instant now) {
    return Update.builder()
        .tableName(orderTable)
        .key(Map.of(OrderDdbSchema.FIELD_ID, s(command.getPrevOrderId())))
        .updateExpression(OrderDdbExpressions.UPDATE_SET_PREPARE_OVERWRITE_CANCEL)
        .conditionExpression(OrderDdbExpressions.CONDITION_PREPARE_OVERWRITE_ALLOWED)
        .expressionAttributeNames(
            withVersionName(
                Map.of(
                    OrderDdbTokens.NAME_ID, OrderDdbSchema.FIELD_ID,
                    OrderDdbTokens.NAME_ST, OrderDdbSchema.FIELD_STATUS,
                    OrderDdbTokens.NAME_UPDATED_AT, OrderDdbSchema.FIELD_UPDATED_AT)))
        .expressionAttributeValues(
            withVersionValues(
                Map.of(
                    OrderDdbTokens.VALUE_PAYMENT_PENDING, s(OrderStatus.PAYMENT_PENDING.getCode()),
                    OrderDdbTokens.VALUE_CANCEL, s(OrderStatus.CANCELLED.getCode()),
                    OrderDdbTokens.VALUE_NOW, n(now.toEpochMilli()))))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();
  }

  public static Put buildPrepareOutboxPut(
      String orderOutboxTable, PrepareOutboxCommand command, Instant now) {
    return Put.builder()
        .tableName(orderOutboxTable)
        .item(prepareOutboxItem(command, now))
        .conditionExpression(OrderDdbExpressions.CONDITION_ATTRIBUTE_NOT_EXISTS_ID_NAME)
        .expressionAttributeNames(Map.of(OrderDdbTokens.NAME_ID, OrderDdbSchema.OUTBOX_FIELD_ID))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();
  }

  private static String updateCreateOrderSummary(String statusCountName) {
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
        + nameOfOrderSummaryField(OrderDdbSchema.FIELD_TOTAL_COUNT)
        + OrderDdbExpressions.CONDITION_UPDATE_CREATE_ORDER_SUMMARY
        + nameOfOrderSummaryField(OrderDdbSchema.FIELD_TOTAL_COUNT)
        + ", "
        + OrderDdbTokens.VALUE_INITIAL_VER
        + ") + "
        + OrderDdbTokens.VALUE_VER_INCREMENT
        + ", "
        + nameOfOrderSummaryField(statusCountName)
        + OrderDdbExpressions.CONDITION_UPDATE_CREATE_ORDER_SUMMARY
        + nameOfOrderSummaryField(statusCountName)
        + ", "
        + OrderDdbTokens.VALUE_INITIAL_VER
        + ") + "
        + OrderDdbTokens.VALUE_VER_INCREMENT;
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

  private static Map<String, String> namesForOrderSummaryFields(String statusCountName) {
    Map<String, String> names = new LinkedHashMap<>();
    names.put(OrderDdbTokens.NAME_SUB, OrderDdbSchema.FIELD_USER_SUB);
    names.put(OrderDdbTokens.NAME_CREATED_AT, OrderDdbSchema.FIELD_CREATED_AT);
    names.put(OrderDdbTokens.NAME_UPDATED_AT, OrderDdbSchema.FIELD_UPDATED_AT);
    names.put(
        nameOfOrderSummaryField(OrderDdbSchema.FIELD_TOTAL_COUNT),
        OrderDdbSchema.FIELD_TOTAL_COUNT);
    names.put(nameOfOrderSummaryField(statusCountName), statusCountName);
    return names;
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

  private static String nameOfOrderSummaryField(String field) {
    return OrderDdbTokens.NAME_FIELD_PREFIX + field;
  }

  private static Map<String, String> namesOfOrder(String... fields) {
    return filterNames(OrderDdbExpressions.namesForOrderFields(), fields);
  }

  private static Map<String, String> filterNames(Map<String, String> source, String... fields) {
    Set<String> targets = Set.of(fields);
    Map<String, String> names = new LinkedHashMap<>();
    for (Map.Entry<String, String> entry : source.entrySet()) {
      if (targets.contains(entry.getValue())) {
        names.put(entry.getKey(), entry.getValue());
      }
    }
    return names;
  }

  private static Map<String, String> withVersionName(Map<String, String> names) {
    Map<String, String> copy = new HashMap<>(names);
    copy.put(OrderDdbTokens.NAME_VER, OrderDdbSchema.FIELD_VER);
    return copy;
  }

  private static Map<String, AttributeValue> withVersionValues(Map<String, AttributeValue> values) {
    Map<String, AttributeValue> copy = new HashMap<>(values);
    copy.put(OrderDdbTokens.VALUE_INITIAL_VER, n(0L));
    copy.put(OrderDdbTokens.VALUE_VER_INCREMENT, n(1L));
    return copy;
  }

  private static String historySummaryId(String orderId) {
    return OrderHistorySummary.ID_PREFIX + orderId;
  }

  private static String aggregationDate(Instant paidAt) {
    return DATE_FORMATTER.format(paidAt.atZone(AGGREGATION_ZONE).toLocalDate());
  }

  private static AttributeValue nullableString(String value) {
    if (value == null || value.isBlank()) {
      return AttributeValue.builder().nul(true).build();
    }
    return s(value);
  }

  private static AttributeValue s(String value) {
    return AttributeValue.fromS(value);
  }

  private static AttributeValue n(long value) {
    return AttributeValue.fromN(Long.toString(value));
  }

}
