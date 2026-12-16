package com.memecommerce.order.infra.delivery.mapper;

import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderHistorySummary;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.entity.OrderSummary;
import com.memecommerce.order.domain.entity.OrderType;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.infra.ddb.constants.OrderDdbExpressions;
import com.memecommerce.order.infra.ddb.constants.OrderDdbTokens;
import com.memecommerce.order.infra.ddb.schema.OrderDdbSchema;
import com.memecommerce.order.port.delivery.usecase.command.AutoConfirmCompletedOrderCommand;
import java.time.Instant;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItem;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsRequest;
import software.amazon.awssdk.services.dynamodb.model.Update;

/** DynamoDB 요청 구성 전용. IO와 업무 정책을 수행하지 않는다. */
public final class AutoConfirmCompletedOrderDdbRequestMapper {
  private AutoConfirmCompletedOrderDdbRequestMapper() {}
  private static final long AUTO_CONFIRM_DELAY_MILLIS = 7L * 24 * 60 * 60 * 1000;

  public static Update orderUpdate(
      AutoConfirmCompletedOrderCommand command,
      Instant now,
      Instant cutoff,
      String configuredOrderTable) {
    return Update.builder()
        .tableName(configuredOrderTable)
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
                Map.entry(":lineOrder", s(OrderType.ORDER.getCode())),
                Map.entry(OrderDdbTokens.VALUE_EMOJI, s(OrderType.EMOJI.getCode())),
                Map.entry(OrderDdbTokens.VALUE_MEME_EMOJI, s(OrderType.MEME_EMOJI.getCode())),
                Map.entry(OrderDdbTokens.VALUE_NOW, n(now.toEpochMilli())),
                Map.entry(
                    OrderDdbTokens.VALUE_IDEMPOTENCY_KEY,
                    s("AUTO_CONFIRM#" + command.getOrderId())),
                Map.entry(OrderDdbTokens.VALUE_VER_INCREMENT, n(1L))))
        .build();
  }

  public static AttributeValue s(String value) {
    return AttributeValue.fromS(value);
  }

  public static AttributeValue n(long value) {
    return AttributeValue.fromN(Long.toString(value));
  }

  public static Update historyUpdate(
      AutoConfirmCompletedOrderCommand command,
      Instant now,
      String configuredOrderTable) {
    return Update.builder()
        .tableName(configuredOrderTable)
        .key(
            Map.of(
                OrderDdbSchema.FIELD_ID, s(OrderHistorySummary.ID_PREFIX + command.getOrderId())))
        .updateExpression(OrderDdbExpressions.UPDATE_HISTORY_UPDATE)
        .conditionExpression(OrderDdbExpressions.CONDITION_ATTRIBUTE_EXISTS_ID_NAME)
        .expressionAttributeNames(
            Map.of(
                OrderDdbTokens.NAME_ID,
                OrderDdbSchema.FIELD_ID,
                OrderDdbTokens.NAME_STATUS,
                OrderDdbSchema.FIELD_STATUS,
                OrderDdbTokens.NAME_UPDATED_AT,
                OrderDdbSchema.FIELD_UPDATED_AT))
        .expressionAttributeValues(
            Map.of(OrderDdbTokens.VALUE_CONFIRMED, s(OrderStatus.CONFIRMED.getCode()), OrderDdbTokens.VALUE_NOW, n(now.toEpochMilli())))
        .build();
  }

  public static Update summaryUpdate(Order order, Instant now, String configuredOrderTable) {
    String sourceCountField =
        switch (order.getStatus()) {
          case COMPLETED -> OrderDdbSchema.FIELD_COMPLETED_COUNT;
          case PAID -> OrderDdbSchema.FIELD_PAID_COUNT;
          default -> throw new OrderCustomException(OrderExceptionCode.CONFLICT);
        };
    return Update.builder()
        .tableName(configuredOrderTable)
        .key(Map.of(OrderDdbSchema.FIELD_ID, s(OrderSummary.idOf(order.getOrderedSub()))))
        .updateExpression(
            OrderDdbExpressions.UPDATE_SUMMARY_UPDATE
                + OrderDdbExpressions.CONDITION_SUMMARY_UPDATE)
        .expressionAttributeNames(
            Map.of(
                OrderDdbTokens.NAME_UPDATED_AT,
                OrderDdbSchema.FIELD_UPDATED_AT,
                OrderDdbTokens.NAME_SOURCE_COUNT,
                sourceCountField,
                OrderDdbTokens.NAME_CONFIRMED_COUNT,
                OrderDdbSchema.FIELD_CONFIRMED_COUNT))
        .expressionAttributeValues(
            Map.of(OrderDdbTokens.VALUE_NOW, n(now.toEpochMilli()), OrderDdbTokens.VALUE_ZERO, n(0L), OrderDdbTokens.VALUE_ONE, n(1L)))
        .build();
  }

  public static TransactWriteItemsRequest buildConfirmTransactWriteItems(
      String configuredOrderTable,
      AutoConfirmCompletedOrderCommand command,
      Instant now,
      Instant cutoff,
      Order before) {
    return TransactWriteItemsRequest.builder()
              .transactItems(
                  TransactWriteItem.builder().update(orderUpdate(command, now, cutoff, configuredOrderTable)).build(),
                  TransactWriteItem.builder().update(historyUpdate(command, now, configuredOrderTable)).build(),
                  TransactWriteItem.builder().update(summaryUpdate(before, now, configuredOrderTable)).build())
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
