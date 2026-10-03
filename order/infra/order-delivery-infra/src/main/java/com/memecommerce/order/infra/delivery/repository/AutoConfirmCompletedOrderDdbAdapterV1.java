package com.memecommerce.order.infra.delivery.repository;

import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderHistorySummary;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.entity.OrderSummary;
import com.memecommerce.order.domain.entity.OrderType;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.infra.ddb.constants.OrderDdbExpressions;
import com.memecommerce.order.infra.ddb.constants.OrderDdbTokens;
import com.memecommerce.order.infra.ddb.mapper.OrderItemMapper;
import com.memecommerce.order.infra.ddb.schema.OrderDdbSchema;
import com.memecommerce.order.port.delivery.usecase.command.AutoConfirmCompletedOrderCommand;
import com.memecommerce.order.port.delivery.usecase.result.AutoConfirmCompletedOrderResult;
import java.time.Instant;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItem;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsRequest;
import software.amazon.awssdk.services.dynamodb.model.TransactionCanceledException;
import software.amazon.awssdk.services.dynamodb.model.Update;

public class AutoConfirmCompletedOrderDdbAdapterV1 {
  private static final long AUTO_CONFIRM_DELAY_MILLIS = 7L * 24 * 60 * 60 * 1000;
  private final DynamoDbClient dynamoDbClient;
  private final String orderTable;

  public AutoConfirmCompletedOrderDdbAdapterV1(DynamoDbClient dynamoDbClient, String orderTable) {
    this.dynamoDbClient = dynamoDbClient;
    this.orderTable = orderTable;
  }

  public AutoConfirmCompletedOrderResult confirm(
      AutoConfirmCompletedOrderCommand command, Instant now) {
    Order before = getById(command.getOrderId());
    if (before.getStatus() == OrderStatus.CONFIRMED) return result(before, false);
    Instant cutoff = now.minusMillis(AUTO_CONFIRM_DELAY_MILLIS);
    try {
      dynamoDbClient.transactWriteItems(
          TransactWriteItemsRequest.builder()
              .transactItems(
                  TransactWriteItem.builder().update(orderUpdate(command, now, cutoff)).build(),
                  TransactWriteItem.builder().update(historyUpdate(command, now)).build(),
                  TransactWriteItem.builder().update(summaryUpdate(before, now)).build())
              .build());
    } catch (TransactionCanceledException exception) {
      Order current = getById(command.getOrderId());
      if (current.getStatus() == OrderStatus.CONFIRMED) return result(current, false);
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
    return result(getById(command.getOrderId()), true);
  }

  private Update orderUpdate(
      AutoConfirmCompletedOrderCommand command, Instant now, Instant cutoff) {
    return Update.builder()
        .tableName(orderTable)
        .key(Map.of(OrderDdbSchema.FIELD_ID, s(command.getOrderId())))
        .updateExpression(
            OrderDdbExpressions.updateStatusWithOccurredAtAndIdempotency(
                OrderDdbTokens.VALUE_CONFIRMED, OrderDdbTokens.VALUE_NOW))
        .conditionExpression(OrderDdbExpressions.conditionAutoConfirmOrder())
        .expressionAttributeNames(
            Map.of(
                OrderDdbTokens.NAME_STATUS,
                OrderDdbSchema.FIELD_STATUS,
                OrderDdbTokens.NAME_UPDATED_AT,
                OrderDdbSchema.FIELD_UPDATED_AT,
                OrderDdbTokens.NAME_IDEMPOTENCY_KEY,
                OrderDdbSchema.FIELD_IDEMPOTENCY_KEY,
                OrderDdbTokens.NAME_VER,
                OrderDdbSchema.FIELD_VER,
                OrderDdbTokens.NAME_COMPLETED_AT,
                OrderDdbSchema.FIELD_COMPLETED_AT,
                OrderDdbTokens.NAME_PAID_AT,
                OrderDdbSchema.FIELD_PAID_AT,
                OrderDdbTokens.NAME_ORDER_TYPE,
                OrderDdbSchema.FIELD_ORDER_TYPE))
        .expressionAttributeValues(
            Map.ofEntries(
                Map.entry(OrderDdbTokens.VALUE_CONFIRMED, s(OrderStatus.CONFIRMED.getCode())),
                Map.entry(OrderDdbTokens.VALUE_COMPLETED, s(OrderStatus.COMPLETED.getCode())),
                Map.entry(OrderDdbTokens.VALUE_PAID, s(OrderStatus.PAID.getCode())),
                Map.entry(OrderDdbTokens.VALUE_CUTOFF, n(cutoff.toEpochMilli())),
                Map.entry(OrderDdbTokens.VALUE_PRODUCT, s(OrderType.PRODUCT.getCode())),
                Map.entry(OrderDdbTokens.VALUE_EMOJI, s(OrderType.EMOJI.getCode())),
                Map.entry(OrderDdbTokens.VALUE_MEME_EMOJI, s(OrderType.MEME_EMOJI.getCode())),
                Map.entry(OrderDdbTokens.VALUE_NOW, n(now.toEpochMilli())),
                Map.entry(
                    OrderDdbTokens.VALUE_IDEMPOTENCY_KEY,
                    s("AUTO_CONFIRM#" + command.getOrderId())),
                Map.entry(OrderDdbTokens.VALUE_VER_INCREMENT, n(1L))))
        .build();
  }

  private Update historyUpdate(AutoConfirmCompletedOrderCommand command, Instant now) {
    return Update.builder()
        .tableName(orderTable)
        .key(
            Map.of(
                OrderDdbSchema.FIELD_ID, s(OrderHistorySummary.ID_PREFIX + command.getOrderId())))
        .updateExpression("SET #status = :confirmed, #updatedAt = :now")
        .conditionExpression("attribute_exists(#id)")
        .expressionAttributeNames(
            Map.of(
                "#id",
                OrderDdbSchema.FIELD_ID,
                "#status",
                OrderDdbSchema.FIELD_STATUS,
                "#updatedAt",
                OrderDdbSchema.FIELD_UPDATED_AT))
        .expressionAttributeValues(
            Map.of(":confirmed", s(OrderStatus.CONFIRMED.getCode()), ":now", n(now.toEpochMilli())))
        .build();
  }

  private Update summaryUpdate(Order order, Instant now) {
    String sourceCountField =
        switch (order.getStatus()) {
          case COMPLETED -> OrderDdbSchema.FIELD_COMPLETED_COUNT;
          case PAID -> OrderDdbSchema.FIELD_PAID_COUNT;
          default -> throw new OrderCustomException(OrderExceptionCode.CONFLICT);
        };
    return Update.builder()
        .tableName(orderTable)
        .key(Map.of(OrderDdbSchema.FIELD_ID, s(OrderSummary.idOf(order.getOrderedSub()))))
        .updateExpression(
            "SET #updatedAt = :now, #sourceCount = if_not_exists(#sourceCount, :zero) - :one,"
                + " #confirmedCount = if_not_exists(#confirmedCount, :zero) + :one")
        .expressionAttributeNames(
            Map.of(
                "#updatedAt",
                OrderDdbSchema.FIELD_UPDATED_AT,
                "#sourceCount",
                sourceCountField,
                "#confirmedCount",
                OrderDdbSchema.FIELD_CONFIRMED_COUNT))
        .expressionAttributeValues(
            Map.of(":now", n(now.toEpochMilli()), ":zero", n(0L), ":one", n(1L)))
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

  private static AutoConfirmCompletedOrderResult result(Order order, boolean transitioned) {
    return new AutoConfirmCompletedOrderResult(
        order.getId(), order.getStatus().getCode(), transitioned);
  }

  private static AttributeValue s(String value) {
    return AttributeValue.fromS(value);
  }

  private static AttributeValue n(long value) {
    return AttributeValue.fromN(Long.toString(value));
  }
}
