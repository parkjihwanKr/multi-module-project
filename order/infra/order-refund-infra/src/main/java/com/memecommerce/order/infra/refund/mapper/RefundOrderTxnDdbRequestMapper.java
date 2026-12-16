package com.memecommerce.order.infra.refund.mapper;

import com.memecommerce.order.domain.entity.OrderHistorySummary;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.entity.OrderSummary;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.infra.ddb.constants.OrderDdbExpressions;
import com.memecommerce.order.infra.ddb.constants.OrderDdbTokens;
import com.memecommerce.order.infra.ddb.outbox.OrderOutboxStatus;
import com.memecommerce.order.infra.ddb.outbox.OrderOutboxType;
import com.memecommerce.order.infra.ddb.schema.OrderDdbSchema;
import com.memecommerce.order.port.refund.usecase.command.RefundSyncOrderCommand;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.Put;
import software.amazon.awssdk.services.dynamodb.model.ReturnValuesOnConditionCheckFailure;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItem;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsRequest;
import software.amazon.awssdk.services.dynamodb.model.Update;
import static com.memecommerce.order.infra.ddb.supoort.OrderTxnDdbSupport.generateOutboxId;
import static com.memecommerce.order.infra.ddb.supoort.OrderTxnDdbSupport.getS;
import static com.memecommerce.order.infra.ddb.supoort.OrderTxnDdbSupport.isConditionalCheckFailed;
import static com.memecommerce.order.infra.ddb.supoort.OrderTxnDdbSupport.n;
import static com.memecommerce.order.infra.ddb.supoort.OrderTxnDdbSupport.s;
import static com.memecommerce.order.infra.ddb.supoort.OrderTxnDdbSupport.validRefundPrefix;

/** DynamoDB 요청 구성 전용. IO와 업무 정책을 수행하지 않는다. */
public final class RefundOrderTxnDdbRequestMapper {
  private RefundOrderTxnDdbRequestMapper() {}

  public static TransactWriteItemsRequest buildRefundTransactWriteItems(
      Update updateOrder,
      Update updateHistory,
      Update updateSummary,
      Put putOrderOutbox) {
    return TransactWriteItemsRequest.builder()
              .transactItems(
                  TransactWriteItem.builder().update(updateOrder).build(),
                  TransactWriteItem.builder().update(updateHistory).build(),
                  TransactWriteItem.builder().update(updateSummary).build(),
                  TransactWriteItem.builder().put(putOrderOutbox).build())
              .build();
  }

  public static Update buildRefundHistoryUpdate(String orderTable, String orderId, Instant now) {
    return Update.builder()
        .tableName(orderTable)
        .key(Map.of(OrderDdbSchema.FIELD_ID, s(OrderHistorySummary.ID_PREFIX + orderId)))
        .updateExpression(OrderDdbExpressions.UPDATE_REFUND_HISTORY_UPDATE)
        .conditionExpression(OrderDdbExpressions.CONDITION_ATTRIBUTE_EXISTS_ID_NAME)
        .expressionAttributeNames(
            Map.of(
                OrderDdbTokens.NAME_ID, OrderDdbSchema.FIELD_ID,
                OrderDdbTokens.NAME_STATUS, OrderDdbSchema.FIELD_STATUS,
                OrderDdbTokens.NAME_UPDATED_AT, OrderDdbSchema.FIELD_UPDATED_AT))
        .expressionAttributeValues(
            Map.of(
                OrderDdbTokens.VALUE_REFUNDING, s(OrderStatus.REFUNDING.getCode()),
                OrderDdbTokens.VALUE_NOW, n(now.toEpochMilli())))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();
  }

  public static Update buildRefundSummaryUpdate(
      String orderTable, String orderedSub, OrderStatus fromStatus, Instant now) {
    String fromCount = statusCountField(fromStatus);
    return Update.builder()
        .tableName(orderTable)
        .key(Map.of(OrderDdbSchema.FIELD_ID, s(OrderSummary.idOf(orderedSub))))
        .updateExpression(OrderDdbExpressions.UPDATE_REFUND_SUMMARY_UPDATE)
        .conditionExpression(OrderDdbExpressions.CONDITION_ATTRIBUTE_EXISTS_ID_NAME)
        .expressionAttributeNames(
            Map.of(
                OrderDdbTokens.NAME_ID, OrderDdbSchema.FIELD_ID,
                OrderDdbTokens.NAME_UPDATED_AT, OrderDdbSchema.FIELD_UPDATED_AT,
                OrderDdbTokens.NAME_FROM_COUNT, fromCount,
                OrderDdbTokens.NAME_REFUNDING_COUNT, OrderDdbSchema.FIELD_REFUNDING_COUNT))
        .expressionAttributeValues(
            Map.of(
                OrderDdbTokens.VALUE_NOW, n(now.toEpochMilli()),
                OrderDdbTokens.VALUE_MINUS_ONE, n(-1L),
                OrderDdbTokens.VALUE_ONE, n(1L)))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();
  }

  public static Update buildRefundSyncOrderUpdate(
      String orderTable, RefundSyncOrderCommand command, Instant now) {
    Map<String, AttributeValue> values =
        withVersionValues(
            Map.of(
                OrderDdbTokens.VALUE_REFUNDING, s(OrderStatus.REFUNDING.getCode()),
                OrderDdbTokens.VALUE_PAID, s(OrderStatus.PAID.getCode()),
                OrderDdbTokens.VALUE_CANCEL_CODE, s(command.getReasonCode()),
                OrderDdbTokens.VALUE_NOW, n(now.toEpochMilli()),
                OrderDdbTokens.VALUE_IDEMPOTENCY_KEY, s(command.getIdempotencyKey())));
    String condition = OrderDdbExpressions.CONDITION_REFUND_SYNC_ORDER_ALLOWED;
    String update = OrderDdbExpressions.UPDATE_SET_REFUND_SYNC;
    if (command.getRefundAmount() != null) {
      condition = "attribute_exists(#id) AND #status IN (:shipping, :completed) AND refundReviewKey = " + OrderDdbTokens.VALUE_IDEMPOTENCY_KEY;
      values.remove(OrderDdbTokens.VALUE_PAID);
      values.put(OrderDdbTokens.VALUE_SHIPPING, s(OrderStatus.SHIPPING.getCode()));
      values.put(OrderDdbTokens.VALUE_COMPLETED, s(OrderStatus.COMPLETED.getCode()));
      values.put(":returnCost", n(command.getReturnShippingCost()));
      values.put(":approvedRefund", n(command.getRefundAmount()));
      values.put(":costEvidence", s(command.getReturnCostEvidence() == null ? "" : command.getReturnCostEvidence()));
      update += ", returnShippingCost = :returnCost, approvedRefundAmount = :approvedRefund, returnCostEvidence = :costEvidence"
          + " REMOVE refundReviewReason, refundReviewKey";
    }
    if (command.getExpectedVer() != null) {
      values.put(OrderDdbTokens.VALUE_EXPECTED_VER, n(command.getExpectedVer()));
      condition += OrderDdbExpressions.OP_AND + OrderDdbExpressions.CONDITION_VERSION_MATCH;
    }

    return Update.builder()
        .tableName(orderTable)
        .key(Map.of(OrderDdbSchema.FIELD_ID, s(command.getOrderId())))
        .updateExpression(update)
        .conditionExpression(condition)
        .expressionAttributeNames(
            withVersionName(
                Map.of(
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
    Map<String, AttributeValue> item = new HashMap<>(Map.ofEntries(
                Map.entry(OrderDdbSchema.OUTBOX_FIELD_ID, s(outboxId)),
                Map.entry(OrderDdbSchema.OUTBOX_FIELD_ORDER_ID, s(command.getOrderId())),
                Map.entry(
                    OrderDdbSchema.OUTBOX_FIELD_IDEMPOTENCY_KEY, s(command.getIdempotencyKey())),
                Map.entry(OrderDdbSchema.OUTBOX_FIELD_TARGET_TYPE, s(command.getTargetType())),
                Map.entry(OrderDdbSchema.OUTBOX_FIELD_TARGET_ID, s(command.getTargetId())),
                Map.entry(OrderDdbSchema.OUTBOX_FIELD_QTY, n(command.getQuantity())),
                Map.entry(OrderDdbSchema.OUTBOX_FIELD_ORDERED_SUB, s(command.getSub())),
                Map.entry(OrderDdbSchema.OUTBOX_FIELD_REASON_CODE, s(command.getReasonCode())),
                Map.entry(
                    OrderDdbSchema.OUTBOX_FIELD_TYPE,
                    s(OrderOutboxType.TYPE_REFUND_REQUESTED.getCode())),
                Map.entry(
                    OrderDdbSchema.OUTBOX_FIELD_STATUS, s(OrderOutboxStatus.PENDING.getCode())),
                Map.entry(OrderDdbSchema.OUTBOX_FIELD_RETRY_COUNT, n(0)),
                Map.entry(OrderDdbSchema.OUTBOX_FIELD_CREATED_AT, n(now.toEpochMilli())),
                Map.entry(OrderDdbSchema.OUTBOX_FIELD_UPDATED_AT, n(now.toEpochMilli()))));
    if (command.getRefundAmount() != null) item.put(OrderDdbSchema.OUTBOX_FIELD_AMOUNT, n(command.getRefundAmount()));
    return Put.builder().tableName(orderOutboxTable).item(item)
        .conditionExpression(OrderDdbExpressions.CONDITION_ATTRIBUTE_NOT_EXISTS_ID_NAME)
        .expressionAttributeNames(Map.of(OrderDdbTokens.NAME_ID, OrderDdbSchema.OUTBOX_FIELD_ID))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();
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

  private static String statusCountField(OrderStatus status) {
    return switch (status) {
      case PAID -> OrderDdbSchema.FIELD_PAID_COUNT;
      case SHIPPING -> OrderDdbSchema.FIELD_SHIPPING_COUNT;
      case COMPLETED -> OrderDdbSchema.FIELD_COMPLETED_COUNT;
      default ->
          throw OrderCustomException.invalidArgument(
              "Refund source status must be PAID, SHIPPING or COMPLETED");
    };
  }

}
