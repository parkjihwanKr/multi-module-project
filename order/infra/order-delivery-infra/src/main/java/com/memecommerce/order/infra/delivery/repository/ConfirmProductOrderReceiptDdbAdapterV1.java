package com.memecommerce.order.infra.delivery.repository;

import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.infra.ddb.constants.OrderDdbExpressions;
import com.memecommerce.order.infra.ddb.constants.OrderDdbTokens;
import com.memecommerce.order.infra.ddb.mapper.OrderItemMapper;
import com.memecommerce.order.infra.ddb.schema.OrderDdbSchema;
import com.memecommerce.order.infra.delivery.validator.ConfirmProductOrderReceiptValidator;
import com.memecommerce.order.port.delivery.usecase.command.ConfirmProductOrderReceiptCommand;
import com.memecommerce.order.port.delivery.usecase.result.ConfirmProductOrderReceiptResult;
import java.time.Instant;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.ReturnValuesOnConditionCheckFailure;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItem;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsRequest;
import software.amazon.awssdk.services.dynamodb.model.TransactionCanceledException;
import software.amazon.awssdk.services.dynamodb.model.Update;

public class ConfirmProductOrderReceiptDdbAdapterV1 {
  private final DynamoDbClient dynamoDbClient;
  private final String orderTable;
  private final ConfirmProductOrderReceiptValidator validator;

  public ConfirmProductOrderReceiptDdbAdapterV1(
      DynamoDbClient dynamoDbClient,
      String orderTable,
      ConfirmProductOrderReceiptValidator validator) {
    this.dynamoDbClient = dynamoDbClient;
    this.orderTable = orderTable;
    this.validator = validator;
  }

  public ConfirmProductOrderReceiptResult confirm(
      ConfirmProductOrderReceiptCommand command, Instant confirmedAt) {
    validator.validate(command, confirmedAt);

    // Order 도메인이 이미 CONFIRMED 상태로 전이된 상태면 바로 응답
    Order before = getById(command.orderId());
    if (before.getStatus() == OrderStatus.CONFIRMED
        && command.idempotencyKey().equals(before.getIdempotencyKey())) {
      return new ConfirmProductOrderReceiptResult(before.getId(), before.getStatus().getCode());
    }

    try {
      dynamoDbClient.transactWriteItems(
          TransactWriteItemsRequest.builder()
              .transactItems(
                  TransactWriteItem.builder()
                      .update(confirmOrderUpdate(command, confirmedAt))
                      .build())
              .build());
    } catch (TransactionCanceledException exception) {
      Order current = getById(command.orderId());
      if (current.getStatus() == OrderStatus.CONFIRMED
          && command.idempotencyKey().equals(current.getIdempotencyKey())) {
        return new ConfirmProductOrderReceiptResult(current.getId(), current.getStatus().getCode());
      }
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }

    Order confirmed = getById(command.orderId());
    return new ConfirmProductOrderReceiptResult(confirmed.getId(), confirmed.getStatus().getCode());
  }

  private Update confirmOrderUpdate(
      ConfirmProductOrderReceiptCommand command, Instant confirmedAt) {
    return Update.builder()
        .tableName(orderTable)
        .key(Map.of(OrderDdbSchema.FIELD_ID, s(command.orderId())))
        .updateExpression(
            OrderDdbExpressions.updateStatusWithOccurredAtAndIdempotency(
                OrderDdbTokens.VALUE_CONFIRMED, OrderDdbTokens.VALUE_UPDATED_AT))
        .conditionExpression(OrderDdbExpressions.conditionConfirmOrderReceiptAllowed())
        .expressionAttributeNames(
            Map.of(
                OrderDdbTokens.NAME_STATUS, OrderDdbSchema.FIELD_STATUS,
                OrderDdbTokens.NAME_UPDATED_AT, OrderDdbSchema.FIELD_UPDATED_AT,
                OrderDdbTokens.NAME_IDEMPOTENCY_KEY, OrderDdbSchema.FIELD_IDEMPOTENCY_KEY,
                OrderDdbTokens.NAME_VER, OrderDdbSchema.FIELD_VER,
                OrderDdbTokens.NAME_ORDERED_SUB, OrderDdbSchema.FIELD_ORDERED_SUB,
                OrderDdbTokens.NAME_ORDER_TYPE, OrderDdbSchema.FIELD_ORDER_TYPE))
        .expressionAttributeValues(
            Map.of(
                OrderDdbTokens.VALUE_CONFIRMED, s(OrderStatus.CONFIRMED.getCode()),
                OrderDdbTokens.VALUE_COMPLETED, s(OrderStatus.COMPLETED.getCode()),
                OrderDdbTokens.VALUE_PAID, s(OrderStatus.PAID.getCode()),
                OrderDdbTokens.VALUE_ORDERED_SUB, s(command.orderedSub()),
                OrderDdbTokens.VALUE_PRODUCT, s("PRODUCT"),
                OrderDdbTokens.VALUE_EMOJI, s("EMOJI"),
                OrderDdbTokens.VALUE_MEME_EMOJI, s("MEME_EMOJI"),
                OrderDdbTokens.VALUE_IDEMPOTENCY_KEY, s(command.idempotencyKey()),
                OrderDdbTokens.VALUE_UPDATED_AT, n(confirmedAt.toEpochMilli()),
                OrderDdbTokens.VALUE_VER_INCREMENT, n(1L)))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();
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
    if (item == null || item.isEmpty())
      throw new OrderCustomException(OrderExceptionCode.NOT_FOUND);
    return OrderItemMapper.toDomain(item);
  }

  private static AttributeValue s(String value) {
    return AttributeValue.fromS(value);
  }

  private static AttributeValue n(long value) {
    return AttributeValue.fromN(Long.toString(value));
  }
}
