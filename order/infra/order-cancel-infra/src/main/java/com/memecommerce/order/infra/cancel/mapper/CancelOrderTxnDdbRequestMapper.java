package com.memecommerce.order.infra.cancel.mapper;

import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.infra.cancel.mapper.CancelOrderItemMapper;
import com.memecommerce.order.infra.ddb.constants.OrderDdbExpressions;
import com.memecommerce.order.infra.ddb.constants.OrderDdbTokens;
import com.memecommerce.order.infra.ddb.schema.OrderDdbSchema;
import com.memecommerce.order.port.cancel.usecase.command.CancelTxnCommand;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.Put;
import software.amazon.awssdk.services.dynamodb.model.ReturnValuesOnConditionCheckFailure;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItem;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsRequest;
import software.amazon.awssdk.services.dynamodb.model.Update;
import static com.memecommerce.order.infra.ddb.supoort.OrderTxnDdbSupport.getS;
import static com.memecommerce.order.infra.ddb.supoort.OrderTxnDdbSupport.n;
import static com.memecommerce.order.infra.ddb.supoort.OrderTxnDdbSupport.s;

/** DynamoDB 요청 구성 전용. IO와 업무 정책을 수행하지 않는다. */
public final class CancelOrderTxnDdbRequestMapper {
  private CancelOrderTxnDdbRequestMapper() {}

  public static TransactWriteItemsRequest buildCancelTransactWriteItems(
      Update updateOrder,
      Put putOutbox) {
    return TransactWriteItemsRequest.builder()
              .transactItems(
                  TransactWriteItem.builder().update(updateOrder).build(),
                  TransactWriteItem.builder().put(putOutbox).build())
              .build();
  }

  public static Update buildCancelOrderUpdate(
      String orderTable, CancelTxnCommand command, Instant now) {
    Map<String, AttributeValue> values =
        withVersionValues(
            Map.of(
                OrderDdbTokens.VALUE_SUB,
                s(command.getOrderedSub()),
                OrderDdbTokens.VALUE_PAYMENT_PENDING,
                s(OrderStatus.PAYMENT_PENDING.getCode()),
                OrderDdbTokens.VALUE_CANCELLED,
                s(OrderStatus.CANCELLED.getCode()),
                OrderDdbTokens.VALUE_IDEMPOTENCY_KEY,
                s(command.getIdempotencyKey()),
                OrderDdbTokens.VALUE_REASON,
                s(command.getReason()),
                OrderDdbTokens.VALUE_REASON_CODE,
                s(command.getReasonCode() == null ? OrderDdbSchema.EMPTY : command.getReasonCode()),
                OrderDdbTokens.VALUE_NOW,
                n(now.toEpochMilli())));
    String condition =
        command.getSellerSub() == null
            ? OrderDdbExpressions.CONDITION_CANCEL_ALLOWED
            : OrderDdbExpressions.CONDITION_ATTRIBUTE_EXISTS_ID_NAME
                + OrderDdbExpressions.OP_AND
                + OrderDdbTokens.NAME_ITEM_OWNER_SUB
                + OrderDdbExpressions.OP_EQUALS
                + OrderDdbTokens.VALUE_ITEM_OWNER_SUB
                + OrderDdbExpressions.CONDITION_CANCEL_ORDER_UPDATE_2
                + OrderDdbTokens.NAME_ST
                + OrderDdbExpressions.OP_EQUALS
                + OrderDdbTokens.VALUE_PAID
                + OrderDdbExpressions.OP_OR
                + OrderDdbTokens.NAME_ST
                + OrderDdbExpressions.OP_EQUALS
                + OrderDdbTokens.VALUE_SHIPPING
                + ")";
    if (command.getSellerSub() != null) {
      values.put(OrderDdbTokens.VALUE_ITEM_OWNER_SUB, s(command.getSellerSub()));
    }
    if (command.getExpectedVer() != null) {
      values.put(OrderDdbTokens.VALUE_EXPECTED_VER, n(command.getExpectedVer()));
      condition += OrderDdbExpressions.OP_AND + OrderDdbExpressions.CONDITION_VERSION_MATCH;
    }

    return Update.builder()
        .tableName(orderTable)
        .key(Map.of(OrderDdbSchema.FIELD_ID, s(command.getId())))
        .updateExpression(OrderDdbExpressions.UPDATE_SET_CANCEL)
        .conditionExpression(condition)
        .expressionAttributeNames(
            withVersionName(
                Map.of(
                    OrderDdbTokens.NAME_ID, OrderDdbSchema.FIELD_ID,
                    OrderDdbTokens.NAME_ORDERED_SUB, OrderDdbSchema.FIELD_ORDERED_SUB,
                    OrderDdbTokens.NAME_ITEM_OWNER_SUB, OrderDdbSchema.FIELD_ITEM_OWNER_SUB,
                    OrderDdbTokens.NAME_ST, OrderDdbSchema.FIELD_STATUS,
                    OrderDdbTokens.NAME_IDEMPOTENCY_KEY, OrderDdbSchema.FIELD_IDEMPOTENCY_KEY,
                    OrderDdbTokens.NAME_UPDATED_AT, OrderDdbSchema.FIELD_UPDATED_AT,
                    OrderDdbTokens.NAME_CANCELLED_AT, OrderDdbSchema.FIELD_CANCELLED_AT,
                    OrderDdbTokens.NAME_CANCEL_REASON, OrderDdbSchema.FIELD_CANCEL_REASON,
                    OrderDdbTokens.NAME_CANCEL_REASON_CODE,
                        OrderDdbSchema.FIELD_CANCEL_REASON_CODE)))
        .expressionAttributeValues(values)
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();
  }

  public static Put buildCancelOutboxPut(
      String orderOutboxTable, CancelTxnCommand command, String outboxId, Instant now) {
    return Put.builder()
        .tableName(orderOutboxTable)
        .item(CancelOrderItemMapper.outboxItemForCancel(command, outboxId, now))
        .conditionExpression(OrderDdbExpressions.CONDITION_ATTRIBUTE_NOT_EXISTS_PK)
        .expressionAttributeNames(Map.of(OrderDdbTokens.NAME_PK, OrderDdbSchema.OUTBOX_FIELD_ID))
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

}
