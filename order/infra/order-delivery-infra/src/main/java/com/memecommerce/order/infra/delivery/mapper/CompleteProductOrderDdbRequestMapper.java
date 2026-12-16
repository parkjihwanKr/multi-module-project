package com.memecommerce.order.infra.delivery.mapper;

import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.infra.ddb.constants.OrderDdbExpressions;
import com.memecommerce.order.infra.ddb.constants.OrderDdbTokens;
import com.memecommerce.order.infra.ddb.schema.OrderDdbSchema;
import com.memecommerce.order.port.delivery.usecase.command.CompleteProductOrderCommand;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.Put;
import software.amazon.awssdk.services.dynamodb.model.ReturnValuesOnConditionCheckFailure;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItem;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsRequest;
import software.amazon.awssdk.services.dynamodb.model.Update;

/** DynamoDB 요청 구성 전용. IO와 업무 정책을 수행하지 않는다. */
public final class CompleteProductOrderDdbRequestMapper {
  private CompleteProductOrderDdbRequestMapper() {}
  private static final String OUTBOX_TYPE = OrderDdbSchema.OUTBOX_TYPE_COMPLETED;

  public static Update completeOrderUpdate(
      CompleteProductOrderCommand command,
      Instant completedAt,
      String configuredOrderTable) {
    return Update.builder()
        .tableName(configuredOrderTable)
        .key(Map.of(OrderDdbSchema.FIELD_ID, s(command.getOrderId())))
        .updateExpression(OrderDdbExpressions.updateCompletedStatusWithIdempotency())
        .conditionExpression(
            OrderDdbExpressions.conditionStatusAndOrderType(OrderDdbTokens.VALUE_SHIPPING))
        .expressionAttributeNames(
            Map.of(
                OrderDdbTokens.NAME_STATUS, OrderDdbSchema.FIELD_STATUS,
                OrderDdbTokens.NAME_UPDATED_AT, OrderDdbSchema.FIELD_UPDATED_AT,
                OrderDdbTokens.NAME_COMPLETED_AT, OrderDdbSchema.FIELD_COMPLETED_AT,
                OrderDdbTokens.NAME_IDEMPOTENCY_KEY, OrderDdbSchema.FIELD_IDEMPOTENCY_KEY,
                OrderDdbTokens.NAME_VER, OrderDdbSchema.FIELD_VER,
                OrderDdbTokens.NAME_ORDER_TYPE, OrderDdbSchema.FIELD_ORDER_TYPE))
        .expressionAttributeValues(
            Map.of(
                OrderDdbTokens.VALUE_SHIPPING, s(OrderStatus.SHIPPING.getCode()),
                OrderDdbTokens.VALUE_COMPLETED, s(OrderStatus.COMPLETED.getCode()),
                OrderDdbTokens.VALUE_PRODUCT, s("PRODUCT"),
                ":lineOrder", s("ORDER"),
                OrderDdbTokens.VALUE_IDEMPOTENCY_KEY, s(command.getIdempotencyKey()),
                OrderDdbTokens.VALUE_COMPLETED_AT, n(completedAt.toEpochMilli()),
                OrderDdbTokens.VALUE_VER_INCREMENT, n(1L)))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();
  }

  public static AttributeValue s(String value) {
    return AttributeValue.fromS(value);
  }

  public static AttributeValue n(long value) {
    return AttributeValue.fromN(Long.toString(value));
  }

  public static Put completedOutboxPut(
      CompleteProductOrderCommand command,
      Order order,
      Instant completedAt,
      String configuredOutboxTable) {
    String outboxId = OUTBOX_TYPE + OrderDdbSchema.OUTBOX_ID_DELIMITER + command.getOrderId();
    Map<String, AttributeValue> item = new HashMap<>();
    item.put(OrderDdbSchema.OUTBOX_FIELD_ID, s(outboxId));
    item.put(OrderDdbSchema.OUTBOX_FIELD_ORDER_ID, s(order.getId()));
    item.put(OrderDdbSchema.OUTBOX_FIELD_ORDER_TYPE, s(order.getOrderType().getCode()));
    item.put(OrderDdbSchema.OUTBOX_FIELD_TARGET_ID, s(order.getTargetId()));
    item.put(OrderDdbSchema.OUTBOX_FIELD_QTY, n(order.getQuantity()));
    item.put(OrderDdbSchema.OUTBOX_FIELD_ORDERED_SUB, s(order.getOrderedSub()));
    item.put(OrderDdbSchema.OUTBOX_FIELD_IDEMPOTENCY_KEY, s(command.getIdempotencyKey()));
    item.put(OrderDdbSchema.OUTBOX_FIELD_TYPE, s(OUTBOX_TYPE));
    item.put(OrderDdbSchema.OUTBOX_FIELD_STATUS, s(OrderDdbSchema.OUTBOX_STATUS_PENDING));
    item.put(OrderDdbSchema.OUTBOX_FIELD_RETRY_COUNT, n(0L));
    item.put(OrderDdbSchema.OUTBOX_FIELD_CREATED_AT, n(completedAt.toEpochMilli()));
    item.put(OrderDdbSchema.OUTBOX_FIELD_UPDATED_AT, n(completedAt.toEpochMilli()));
    return Put.builder()
        .tableName(configuredOutboxTable)
        .item(item)
        .conditionExpression(OrderDdbExpressions.CONDITION_ATTRIBUTE_NOT_EXISTS_ID_NAME)
        .expressionAttributeNames(Map.of(OrderDdbTokens.NAME_ID, OrderDdbSchema.OUTBOX_FIELD_ID))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();
  }

  public static TransactWriteItemsRequest buildCompleteTransactWriteItems(
      String configuredOrderTable,
      CompleteProductOrderCommand command,
      Instant completedAt,
      String configuredOutboxTable,
      Order before) {
    return TransactWriteItemsRequest.builder()
              .transactItems(
                  TransactWriteItem.builder()
                      .update(completeOrderUpdate(command, completedAt, configuredOrderTable))
                      .build(),
                  TransactWriteItem.builder()
                      .put(completedOutboxPut(command, before, completedAt, configuredOutboxTable))
                      .build())
              .build();
  }

  public static GetItemRequest buildGetByIdGetItem(String configuredOrderTable, String orderId) {
    return GetItemRequest.builder()
                    .tableName(configuredOrderTable)
                    .key(Map.of(OrderDdbSchema.FIELD_ID, s(orderId)))
                    .consistentRead(true)
                    .build();
  }
}
