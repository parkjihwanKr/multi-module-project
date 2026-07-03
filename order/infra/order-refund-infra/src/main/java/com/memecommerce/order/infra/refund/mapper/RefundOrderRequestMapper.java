package com.memecommerce.order.infra.refund.mapper;

import static com.memecommerce.order.infra.ddb.supoort.OrderTxnDdbSupport.n;
import static com.memecommerce.order.infra.ddb.supoort.OrderTxnDdbSupport.s;

import com.memecommerce.order.domain.entity.OrderStatus;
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
import software.amazon.awssdk.services.dynamodb.model.Update;
public class RefundOrderRequestMapper {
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
}
