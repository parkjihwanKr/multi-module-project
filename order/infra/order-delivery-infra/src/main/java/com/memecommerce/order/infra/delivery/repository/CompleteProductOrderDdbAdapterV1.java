package com.memecommerce.order.infra.delivery.repository;

import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.infra.ddb.constants.OrderDdbExpressions;
import com.memecommerce.order.infra.ddb.constants.OrderDdbTokens;
import com.memecommerce.order.infra.ddb.mapper.OrderItemMapper;
import com.memecommerce.order.infra.ddb.schema.OrderDdbSchema;
import com.memecommerce.order.infra.delivery.validator.CompleteProductOrderValidator;
import com.memecommerce.order.port.delivery.usecase.command.CompleteProductOrderCommand;
import com.memecommerce.order.port.delivery.usecase.result.CompleteProductOrderResult;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.Put;
import software.amazon.awssdk.services.dynamodb.model.ReturnValuesOnConditionCheckFailure;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItem;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsRequest;
import software.amazon.awssdk.services.dynamodb.model.TransactionCanceledException;
import software.amazon.awssdk.services.dynamodb.model.Update;

public class CompleteProductOrderDdbAdapterV1 {
  private static final String OUTBOX_TYPE = OrderDdbSchema.OUTBOX_TYPE_COMPLETED;

  private final DynamoDbClient dynamoDbClient;
  private final String orderTable;
  private final String outboxTable;
  private final CompleteProductOrderValidator validator;

  public CompleteProductOrderDdbAdapterV1(
      DynamoDbClient dynamoDbClient,
      String orderTable,
      String outboxTable,
      CompleteProductOrderValidator validator) {
    this.dynamoDbClient = dynamoDbClient;
    this.orderTable = orderTable;
    this.outboxTable = outboxTable;
    this.validator = validator;
  }

  public CompleteProductOrderResult complete(
      CompleteProductOrderCommand command, Instant completedAt) {
    validator.validate(command, completedAt);

    Order before = getById(command.getOrderId());
    if (isCompletedBy(command, before)) {
      return result(before);
    }

    try {
      dynamoDbClient.transactWriteItems(
          TransactWriteItemsRequest.builder()
              .transactItems(
                  TransactWriteItem.builder()
                      .update(completeOrderUpdate(command, completedAt))
                      .build(),
                  TransactWriteItem.builder()
                      .put(completedOutboxPut(command, before, completedAt))
                      .build())
              .build());
    } catch (TransactionCanceledException exception) {
      Order current = getById(command.getOrderId());
      if (isCompletedBy(command, current)) {
        return result(current);
      }
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }

    return result(getById(command.getOrderId()));
  }

  private Update completeOrderUpdate(CompleteProductOrderCommand command, Instant completedAt) {
    return Update.builder()
        .tableName(orderTable)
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
                OrderDdbTokens.VALUE_IDEMPOTENCY_KEY, s(command.getIdempotencyKey()),
                OrderDdbTokens.VALUE_COMPLETED_AT, n(completedAt.toEpochMilli()),
                OrderDdbTokens.VALUE_VER_INCREMENT, n(1L)))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();
  }

  private Put completedOutboxPut(
      CompleteProductOrderCommand command, Order order, Instant completedAt) {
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
        .tableName(outboxTable)
        .item(item)
        .conditionExpression(OrderDdbExpressions.CONDITION_ATTRIBUTE_NOT_EXISTS_ID_NAME)
        .expressionAttributeNames(Map.of(OrderDdbTokens.NAME_ID, OrderDdbSchema.OUTBOX_FIELD_ID))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();
  }

  private static boolean isCompletedBy(CompleteProductOrderCommand command, Order order) {
    return order.getStatus() == OrderStatus.COMPLETED
        && command.getIdempotencyKey().equals(order.getIdempotencyKey());
  }

  private static CompleteProductOrderResult result(Order order) {
    return new CompleteProductOrderResult(order.getId(), order.getStatus().getCode());
  }

  private Order getById(String orderId) {
    Map<String, AttributeValue> item =
        dynamoDbClient
            .getItem(
                GetItemRequest.builder()
                    .tableName(orderTable)
                    .key(Map.of(OrderDdbSchema.FIELD_ID, s(orderId)))
                    .consistentRead(true)
                    .build())
            .item();
    if (item == null || item.isEmpty()) {
      throw new OrderCustomException(OrderExceptionCode.NOT_FOUND);
    }
    return OrderItemMapper.toDomain(item);
  }

  private static AttributeValue s(String value) {
    return AttributeValue.fromS(value);
  }

  private static AttributeValue n(long value) {
    return AttributeValue.fromN(Long.toString(value));
  }
}
