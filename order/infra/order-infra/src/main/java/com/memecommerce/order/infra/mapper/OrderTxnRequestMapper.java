package com.memecommerce.order.infra.mapper;

import static com.memecommerce.order.infra.mapper.OrderTxnItemMapper.orderItemForPrepare;
import static com.memecommerce.order.infra.mapper.OrderTxnItemMapper.outboxItemForCancel;
import static com.memecommerce.order.infra.mapper.OrderTxnItemMapper.paymentConfirmedOutboxItem;
import static com.memecommerce.order.infra.mapper.OrderTxnItemMapper.prepareOutboxItem;

import com.memecommerce.order.domain.entity.OrderHistorySummary;
import com.memecommerce.order.domain.entity.OrderProductDailySummary;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.entity.OrderSummary;
import com.memecommerce.order.infra.ddb.constants.OrderDdbExpressions;
import com.memecommerce.order.infra.ddb.schema.OrderDdbSchema;
import com.memecommerce.order.infra.ddb.constants.OrderDdbTokens;
import com.memecommerce.order.infra.ddb.outbox.OrderOutboxStatus;
import com.memecommerce.order.infra.ddb.outbox.OrderOutboxType;
import com.memecommerce.order.port.usecase.general.command.RefundSyncOrderCommand;
import com.memecommerce.order.port.usecase.txn.command.CancelTxnCommand;
import com.memecommerce.order.port.usecase.txn.command.DraftPrepareCommand;
import com.memecommerce.order.port.usecase.txn.command.PatchTxnCommand;
import com.memecommerce.order.port.usecase.txn.command.PrepareOutboxCommand;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.Put;
import software.amazon.awssdk.services.dynamodb.model.ReturnValuesOnConditionCheckFailure;
import software.amazon.awssdk.services.dynamodb.model.Update;

public final class OrderTxnRequestMapper {
  private static final ZoneId AGGREGATION_ZONE = ZoneId.of("Asia/Seoul");
  private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ISO_LOCAL_DATE;

  private OrderTxnRequestMapper() {}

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
    item.put(OrderDdbSchema.FIELD_ITEM_COVER_IMAGE_KEY, nullableString(command.getItemCoverImageKey()));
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
        .expressionAttributeNames(namesForOrderSummaryFields(
            OrderDdbSchema.FIELD_PAYMENT_PENDING_COUNT))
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
        .expressionAttributeNames(withVersionName(Map.of(
            OrderDdbTokens.NAME_STATUS, OrderDdbSchema.FIELD_STATUS,
            OrderDdbTokens.NAME_PAID_AT, OrderDdbSchema.FIELD_PAID_AT,
            OrderDdbTokens.NAME_UPDATED_AT, OrderDdbSchema.FIELD_UPDATED_AT)))
        .expressionAttributeValues(withVersionValues(Map.of(
            OrderDdbTokens.VALUE_PAID, s(targetStatus.getCode()),
            OrderDdbTokens.VALUE_PREPARE, s(OrderStatus.PREPARE.getCode()),
            OrderDdbTokens.VALUE_PAYMENT_PENDING, s(OrderStatus.PAYMENT_PENDING.getCode()),
            OrderDdbTokens.VALUE_PAID_AT, n(now.toEpochMilli()),
            OrderDdbTokens.VALUE_UPDATED_AT, n(now.toEpochMilli()))))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();
  }

  public static Update buildMarkPaidOrderHistorySummaryUpdate(
      String orderTable, String orderId, Instant now) {
    return buildMarkOrderHistorySummaryStatusUpdate(orderTable, orderId, OrderStatus.PAID, now);
  }

  public static Update buildMarkOrderHistorySummaryStatusUpdate(
      String orderTable, String orderId, OrderStatus targetStatus, Instant now) {
    return Update.builder()
        .tableName(orderTable)
        .key(Map.of(OrderDdbSchema.FIELD_ID, s(historySummaryId(orderId))))
        .updateExpression("SET "
            + OrderDdbTokens.NAME_STATUS + " = " + OrderDdbTokens.VALUE_PAID
            + ", " + OrderDdbTokens.NAME_PAID_AT + " = " + OrderDdbTokens.VALUE_PAID_AT
            + ", " + OrderDdbTokens.NAME_UPDATED_AT + " = " + OrderDdbTokens.VALUE_UPDATED_AT)
        .conditionExpression(OrderDdbExpressions.CONDITION_ATTRIBUTE_EXISTS_ID_NAME)
        .expressionAttributeNames(Map.of(
            OrderDdbTokens.NAME_ID, OrderDdbSchema.FIELD_ID,
            OrderDdbTokens.NAME_STATUS, OrderDdbSchema.FIELD_STATUS,
            OrderDdbTokens.NAME_PAID_AT, OrderDdbSchema.FIELD_PAID_AT,
            OrderDdbTokens.NAME_UPDATED_AT, OrderDdbSchema.FIELD_UPDATED_AT))
        .expressionAttributeValues(Map.of(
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

  public static Update buildPrepareReuseUpdate(
      String orderTable, DraftPrepareCommand command, Instant now) {
    return Update.builder()
        .tableName(orderTable)
        .key(Map.of(OrderDdbSchema.FIELD_ID, s(command.getCurrentOrderId())))
        .updateExpression(OrderDdbExpressions.UPDATE_SET_PREPARE_REUSE)
        .conditionExpression(OrderDdbExpressions.CONDITION_PREPARE_REUSE_ALLOWED)
        .expressionAttributeNames(withVersionName(Map.of(
            OrderDdbTokens.NAME_ID, OrderDdbSchema.FIELD_ID,
            OrderDdbTokens.NAME_ST, OrderDdbSchema.FIELD_STATUS,
            OrderDdbTokens.NAME_IDEMPOTENCY_KEY, OrderDdbSchema.FIELD_IDEMPOTENCY_KEY,
            OrderDdbTokens.NAME_RECIPIENT_NAME, OrderDdbSchema.FIELD_RECIPIENT_NAME,
            OrderDdbTokens.NAME_RECIPIENT_PHONE, OrderDdbSchema.FIELD_RECIPIENT_PHONE_NUMBER,
            OrderDdbTokens.NAME_RECIPIENT_ADDRESS, OrderDdbSchema.FIELD_RECIPIENT_ADDRESS,
            OrderDdbTokens.NAME_SHIPPING_MEMO, OrderDdbSchema.FIELD_SHIPPING_MEMO,
            OrderDdbTokens.NAME_UPDATED_AT, OrderDdbSchema.FIELD_UPDATED_AT)))
        .expressionAttributeValues(withVersionValues(Map.of(
            OrderDdbTokens.VALUE_PAYMENT_PENDING, s(OrderStatus.PAYMENT_PENDING.getCode()),
            OrderDdbTokens.VALUE_IDEMPOTENCY_KEY, s(command.getIdempotencyKey()),
            OrderDdbTokens.VALUE_RECIPIENT_NAME, s(command.getRecipientName()),
            OrderDdbTokens.VALUE_RECIPIENT_PHONE, s(command.getRecipientPhoneNumber()),
            OrderDdbTokens.VALUE_RECIPIENT_ADDRESS, s(command.getRecipientAddress()),
            OrderDdbTokens.VALUE_SHIPPING_MEMO,
            s(command.getShippingMemo() == null ? OrderDdbSchema.EMPTY : command.getShippingMemo()),
            OrderDdbTokens.VALUE_NOW, n(now.toEpochMilli()))))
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
        s(command.getPaymentProvider() == null ? OrderDdbSchema.EMPTY : command.getPaymentProvider()));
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

    String condition = command.getExpectedVer() == null
        ? OrderDdbExpressions.CONDITION_PATCH_ALLOWED
        : OrderDdbExpressions.CONDITION_PATCH_ALLOWED
            + " AND "
            + OrderDdbExpressions.CONDITION_VERSION_MATCH;

    return Update.builder()
        .tableName(orderTable)
        .key(Map.of(OrderDdbSchema.FIELD_ID, s(command.getOrderId())))
        .updateExpression(OrderDdbExpressions.UPDATE_SET_PATCH_PAYMENT)
        .conditionExpression(condition)
        .expressionAttributeNames(withVersionName(namesOfOrder(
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
        .expressionAttributeNames(withVersionName(Map.of(
            OrderDdbTokens.NAME_ID, OrderDdbSchema.FIELD_ID,
            OrderDdbTokens.NAME_ST, OrderDdbSchema.FIELD_STATUS,
            OrderDdbTokens.NAME_UPDATED_AT, OrderDdbSchema.FIELD_UPDATED_AT)))
        .expressionAttributeValues(withVersionValues(Map.of(
            OrderDdbTokens.VALUE_PAYMENT_PENDING, s(OrderStatus.PAYMENT_PENDING.getCode()),
            OrderDdbTokens.VALUE_CANCEL, s(OrderStatus.CANCELLED.getCode()),
            OrderDdbTokens.VALUE_NOW, n(now.toEpochMilli()))))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();
  }

  public static Update buildCancelOrderUpdate(
      String orderTable, CancelTxnCommand command, Instant now) {
    Map<String, AttributeValue> values = withVersionValues(Map.of(
        OrderDdbTokens.VALUE_SUB, s(command.getOrderedSub()),
        OrderDdbTokens.VALUE_PAYMENT_PENDING, s(OrderStatus.PAYMENT_PENDING.getCode()),
        OrderDdbTokens.VALUE_CANCELLED, s(OrderStatus.CANCELLED.getCode()),
        OrderDdbTokens.VALUE_IDEMPOTENCY_KEY, s(command.getIdempotencyKey()),
        OrderDdbTokens.VALUE_REASON, s(command.getReason()),
        OrderDdbTokens.VALUE_REASON_CODE,
        s(command.getReasonCode() == null ? OrderDdbSchema.EMPTY : command.getReasonCode()),
        OrderDdbTokens.VALUE_NOW, n(now.toEpochMilli())));
    String condition = OrderDdbExpressions.CONDITION_CANCEL_ALLOWED;
    if (command.getExpectedVer() != null) {
      values.put(OrderDdbTokens.VALUE_EXPECTED_VER, n(command.getExpectedVer()));
      condition += " AND " + OrderDdbExpressions.CONDITION_VERSION_MATCH;
    }

    return Update.builder()
        .tableName(orderTable)
        .key(Map.of(OrderDdbSchema.FIELD_ID, s(command.getId())))
        .updateExpression(OrderDdbExpressions.UPDATE_SET_CANCEL)
        .conditionExpression(condition)
        .expressionAttributeNames(withVersionName(Map.of(
            OrderDdbTokens.NAME_ID, OrderDdbSchema.FIELD_ID,
            OrderDdbTokens.NAME_ORDERED_SUB, OrderDdbSchema.FIELD_ORDERED_SUB,
            OrderDdbTokens.NAME_ST, OrderDdbSchema.FIELD_STATUS,
            OrderDdbTokens.NAME_IDEMPOTENCY_KEY, OrderDdbSchema.FIELD_IDEMPOTENCY_KEY,
            OrderDdbTokens.NAME_UPDATED_AT, OrderDdbSchema.FIELD_UPDATED_AT,
            OrderDdbTokens.NAME_CANCELLED_AT, OrderDdbSchema.FIELD_CANCELLED_AT,
            OrderDdbTokens.NAME_CANCEL_REASON, OrderDdbSchema.FIELD_CANCEL_REASON,
            OrderDdbTokens.NAME_CANCEL_REASON_CODE, OrderDdbSchema.FIELD_CANCEL_REASON_CODE)))
        .expressionAttributeValues(values)
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();
  }

  public static Put buildCancelOutboxPut(
      String orderOutboxTable, CancelTxnCommand command, String outboxId, Instant now) {
    return Put.builder()
        .tableName(orderOutboxTable)
        .item(outboxItemForCancel(command, outboxId, now))
        .conditionExpression(OrderDdbExpressions.CONDITION_ATTRIBUTE_NOT_EXISTS_PK)
        .expressionAttributeNames(Map.of(OrderDdbTokens.NAME_PK, OrderDdbSchema.OUTBOX_FIELD_ID))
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

  public static Put buildPaymentConfirmedOutboxPut(
      String orderOutboxTable, PatchTxnCommand command, Instant now) {
    return Put.builder()
        .tableName(orderOutboxTable)
        .item(paymentConfirmedOutboxItem(command, now))
        .conditionExpression(OrderDdbExpressions.CONDITION_ATTRIBUTE_NOT_EXISTS_ID_NAME)
        .expressionAttributeNames(Map.of(OrderDdbTokens.NAME_ID, OrderDdbSchema.OUTBOX_FIELD_ID))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();
  }

  public static Update buildOutboxPublishedUpdate(String orderOutboxTable, String outboxId, Instant now) {
    return outboxStatusUpdate(
        orderOutboxTable,
        outboxId,
        OrderDdbExpressions.UPDATE_SET_OUTBOX_PUBLISHED,
        OrderDdbExpressions.CONDITION_OUTBOX_PENDING,
        Map.of(
            OrderDdbTokens.VALUE_PENDING, s(OrderDdbSchema.OUTBOX_STATUS_PENDING),
            OrderDdbTokens.VALUE_PUBLISHED, s(OrderDdbSchema.OUTBOX_STATUS_PUBLISHED),
            OrderDdbTokens.VALUE_NOW, n(now.toEpochMilli())));
  }

  public static Update buildOutboxProcessingUpdate(String orderOutboxTable, String outboxId, Instant now) {
    return outboxStatusUpdate(
        orderOutboxTable,
        outboxId,
        OrderDdbExpressions.UPDATE_SET_OUTBOX_PROCESSING,
        OrderDdbExpressions.CONDITION_OUTBOX_PENDING,
        Map.of(
            OrderDdbTokens.VALUE_PENDING, s(OrderDdbSchema.OUTBOX_STATUS_PENDING),
            OrderDdbTokens.VALUE_PROCESSING, s(OrderDdbSchema.OUTBOX_STATUS_PROCESSING),
            OrderDdbTokens.VALUE_NOW, n(now.toEpochMilli())));
  }

  public static Update buildOutboxDoneUpdate(String orderOutboxTable, String outboxId, Instant now) {
    return outboxStatusUpdate(
        orderOutboxTable,
        outboxId,
        OrderDdbExpressions.UPDATE_SET_OUTBOX_DONE,
        OrderDdbExpressions.CONDITION_OUTBOX_DONE_ALLOWED,
        Map.of(
            OrderDdbTokens.VALUE_PENDING, s(OrderOutboxStatus.PENDING.getCode()),
            OrderDdbTokens.VALUE_PUBLISHED, s(OrderOutboxStatus.PUBLISHED.getCode()),
            OrderDdbTokens.VALUE_PROCESSING, s(OrderOutboxStatus.PROCESSING.getCode()),
            OrderDdbTokens.VALUE_DONE, s(OrderOutboxStatus.DONE.getCode()),
            OrderDdbTokens.VALUE_NOW, n(now.toEpochMilli())));
  }

  public static Update buildRefundDoneOrderUpdate(
      String orderTable, String orderId, String refundIdemKey, Instant now) {
    return Update.builder()
        .tableName(orderTable)
        .key(Map.of(OrderDdbSchema.FIELD_ID, s(orderId)))
        .updateExpression(OrderDdbExpressions.UPDATE_SET_REFUND_DONE)
        .conditionExpression(OrderDdbExpressions.CONDITION_REFUND_MARK_DONE_ORDER_ALLOWED)
        .expressionAttributeNames(withVersionName(Map.of(
            OrderDdbTokens.NAME_ID, OrderDdbSchema.FIELD_ID,
            OrderDdbTokens.NAME_ST, OrderDdbSchema.FIELD_STATUS,
            OrderDdbTokens.NAME_UPDATED_AT, OrderDdbSchema.FIELD_UPDATED_AT,
            OrderDdbTokens.NAME_IDEMPOTENCY_KEY, OrderDdbSchema.FIELD_IDEMPOTENCY_KEY)))
        .expressionAttributeValues(withVersionValues(Map.of(
            OrderDdbTokens.VALUE_REFUNDING, s(OrderStatus.REFUNDING.getCode()),
            OrderDdbTokens.VALUE_REFUNDED, s(OrderStatus.REFUNDED.getCode()),
            OrderDdbTokens.VALUE_IDEMPOTENCY_KEY, s(refundIdemKey),
            OrderDdbTokens.VALUE_NOW, n(now.toEpochMilli()))))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();
  }

  public static Update buildRefundDoneOutboxUpdate(
      String orderOutboxTable, String outboxId, Instant now) {
    return outboxStatusUpdate(
        orderOutboxTable,
        outboxId,
        OrderDdbExpressions.UPDATE_SET_OUTBOX_DONE,
        OrderDdbExpressions.CONDITION_OUTBOX_DONE_FROM_PROCESSING_OR_PENDING,
        Map.of(
            OrderDdbTokens.VALUE_PENDING, s(OrderOutboxStatus.PENDING.getCode()),
            OrderDdbTokens.VALUE_PROCESSING, s(OrderOutboxStatus.PROCESSING.getCode()),
            OrderDdbTokens.VALUE_DONE, s(OrderOutboxStatus.DONE.getCode()),
            OrderDdbTokens.VALUE_NOW, n(now.toEpochMilli())));
  }

  public static Update buildOutboxFailedUpdate(
      String orderOutboxTable, String outboxId, String lastError, Instant now) {
    return outboxStatusUpdate(
        orderOutboxTable,
        outboxId,
        OrderDdbExpressions.UPDATE_SET_OUTBOX_FAILED,
        OrderDdbExpressions.CONDITION_ATTRIBUTE_EXISTS_ID_NAME,
        Map.of(
            OrderDdbTokens.VALUE_FAILED, s(OrderDdbSchema.OUTBOX_STATUS_FAILED),
            OrderDdbTokens.VALUE_ERROR,
            s(lastError == null ? OrderDdbSchema.EMPTY : lastError),
            OrderDdbTokens.VALUE_NOW, n(now.toEpochMilli())));
  }

  public static Update buildRefundSyncOrderUpdate(
      String orderTable, RefundSyncOrderCommand command, Instant now) {
    Map<String, AttributeValue> values = withVersionValues(Map.of(
        OrderDdbTokens.VALUE_REFUNDING, s(OrderStatus.REFUNDING.getCode()),
        OrderDdbTokens.VALUE_SHIPPING, s(OrderStatus.SHIPPING.getCode()),
        OrderDdbTokens.VALUE_COMPLETED, s(OrderStatus.COMPLETED.getCode()),
        OrderDdbTokens.VALUE_PAID, s(OrderStatus.PAID.getCode()),
        OrderDdbTokens.VALUE_CANCEL_CODE, s(command.getReasonCode()),
        OrderDdbTokens.VALUE_NOW, n(now.toEpochMilli()),
        OrderDdbTokens.VALUE_IDEMPOTENCY_KEY, s(command.getIdempotencyKey())));
    String condition = OrderDdbExpressions.CONDITION_REFUND_SYNC_ORDER_ALLOWED;
    if (command.getExpectedVer() != null) {
      values.put(OrderDdbTokens.VALUE_EXPECTED_VER, n(command.getExpectedVer()));
      condition += " AND " + OrderDdbExpressions.CONDITION_VERSION_MATCH;
    }

    return Update.builder()
        .tableName(orderTable)
        .key(Map.of(OrderDdbSchema.FIELD_ID, s(command.getOrderId())))
        .updateExpression(OrderDdbExpressions.UPDATE_SET_REFUND_SYNC)
        .conditionExpression(condition)
        .expressionAttributeNames(withVersionName(Map.of(
            OrderDdbTokens.NAME_ID, OrderDdbSchema.FIELD_ID,
            OrderDdbTokens.NAME_STATUS, OrderDdbSchema.FIELD_STATUS,
            OrderDdbTokens.NAME_CANCELLED_AT, OrderDdbSchema.FIELD_CANCELLED_AT,
            OrderDdbTokens.NAME_CANCEL_CODE, OrderDdbSchema.FIELD_CANCEL_CODE,
            OrderDdbTokens.NAME_UPDATED_AT, OrderDdbSchema.FIELD_UPDATED_AT,
            OrderDdbTokens.NAME_IDEMPOTENCY_KEY, OrderDdbSchema.FIELD_IDEMPOTENCY_KEY)))
        .expressionAttributeValues(values)
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();
  }

  public static Put buildRefundSyncOutboxPut(
      String orderOutboxTable, RefundSyncOrderCommand command, String outboxId, Instant now) {
    return Put.builder()
        .tableName(orderOutboxTable)
        .item(Map.ofEntries(
            Map.entry(OrderDdbSchema.OUTBOX_FIELD_ID, s(outboxId)),
            Map.entry(OrderDdbSchema.OUTBOX_FIELD_ORDER_ID, s(command.getOrderId())),
            Map.entry(OrderDdbSchema.OUTBOX_FIELD_IDEMPOTENCY_KEY, s(command.getIdempotencyKey())),
            Map.entry(OrderDdbSchema.OUTBOX_FIELD_TARGET_TYPE, s(command.getTargetType())),
            Map.entry(OrderDdbSchema.OUTBOX_FIELD_TARGET_ID, s(command.getTargetId())),
            Map.entry(OrderDdbSchema.OUTBOX_FIELD_QTY, n(command.getQuantity())),
            Map.entry(OrderDdbSchema.OUTBOX_FIELD_ORDERED_SUB, s(command.getSub())),
            Map.entry(OrderDdbSchema.OUTBOX_FIELD_REASON_CODE, s(command.getReasonCode())),
            Map.entry(OrderDdbSchema.OUTBOX_FIELD_TYPE, s(OrderOutboxType.TYPE_REFUND_REQUESTED.getCode())),
            Map.entry(OrderDdbSchema.OUTBOX_FIELD_STATUS, s(OrderOutboxStatus.PENDING.getCode())),
            Map.entry(OrderDdbSchema.OUTBOX_FIELD_RETRY_COUNT, n(0)),
            Map.entry(OrderDdbSchema.OUTBOX_FIELD_CREATED_AT, n(now.toEpochMilli())),
            Map.entry(OrderDdbSchema.OUTBOX_FIELD_UPDATED_AT, n(now.toEpochMilli()))))
        .conditionExpression(OrderDdbExpressions.CONDITION_ATTRIBUTE_NOT_EXISTS_ID_NAME)
        .expressionAttributeNames(Map.of(OrderDdbTokens.NAME_ID, OrderDdbSchema.OUTBOX_FIELD_ID))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();
  }

  private static Update outboxStatusUpdate(
      String orderOutboxTable,
      String outboxId,
      String updateExpression,
      String conditionExpression,
      Map<String, AttributeValue> values) {
    return Update.builder()
        .tableName(orderOutboxTable)
        .key(Map.of(OrderDdbSchema.OUTBOX_FIELD_ID, s(outboxId)))
        .updateExpression(updateExpression)
        .conditionExpression(conditionExpression)
        .expressionAttributeNames(Map.of(
            OrderDdbTokens.NAME_ID, OrderDdbSchema.OUTBOX_FIELD_ID,
            OrderDdbTokens.NAME_ST, OrderDdbSchema.OUTBOX_FIELD_STATUS,
            OrderDdbTokens.NAME_LAST_ERROR, OrderDdbSchema.OUTBOX_FIELD_LAST_ERROR,
            OrderDdbTokens.NAME_UPDATED_AT, OrderDdbSchema.OUTBOX_FIELD_UPDATED_AT))
        .expressionAttributeValues(values)
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();
  }

  private static String updateCreateOrderSummary(String statusCountName) {
    return "SET "
        + OrderDdbTokens.NAME_SUB + " = if_not_exists(" + OrderDdbTokens.NAME_SUB
        + ", " + OrderDdbTokens.VALUE_SUB + "), "
        + OrderDdbTokens.NAME_UPDATED_AT + " = " + OrderDdbTokens.VALUE_NOW + ", "
        + OrderDdbTokens.NAME_CREATED_AT + " = if_not_exists(" + OrderDdbTokens.NAME_CREATED_AT
        + ", " + OrderDdbTokens.VALUE_NOW + "), "
        + nameOfOrderSummaryField(OrderDdbSchema.FIELD_TOTAL_COUNT)
        + " = if_not_exists(" + nameOfOrderSummaryField(OrderDdbSchema.FIELD_TOTAL_COUNT)
        + ", " + OrderDdbTokens.VALUE_INITIAL_VER + ") + " + OrderDdbTokens.VALUE_VER_INCREMENT
        + ", "
        + nameOfOrderSummaryField(statusCountName)
        + " = if_not_exists(" + nameOfOrderSummaryField(statusCountName)
        + ", " + OrderDdbTokens.VALUE_INITIAL_VER + ") + " + OrderDdbTokens.VALUE_VER_INCREMENT;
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

  private static Map<String, String> namesForOrderSummaryFields(String statusCountName) {
    Map<String, String> names = new LinkedHashMap<>();
    names.put(OrderDdbTokens.NAME_SUB, OrderDdbSchema.FIELD_USER_SUB);
    names.put(OrderDdbTokens.NAME_CREATED_AT, OrderDdbSchema.FIELD_CREATED_AT);
    names.put(OrderDdbTokens.NAME_UPDATED_AT, OrderDdbSchema.FIELD_UPDATED_AT);
    names.put(nameOfOrderSummaryField(OrderDdbSchema.FIELD_TOTAL_COUNT), OrderDdbSchema.FIELD_TOTAL_COUNT);
    names.put(nameOfOrderSummaryField(statusCountName), statusCountName);
    return names;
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

  private static String nameOfOrderSummaryField(String field) {
    return OrderDdbTokens.NAME_FIELD_PREFIX + field;
  }

  private static Map<String, String> namesOfOrder(String... fields) {
    return filterNames(OrderDdbExpressions.namesForOrderFields(), fields);
  }

  private static Map<String, String> filterNames(Map<String, String> source, String... fields) {
    java.util.Set<String> targets = java.util.Set.of(fields);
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
