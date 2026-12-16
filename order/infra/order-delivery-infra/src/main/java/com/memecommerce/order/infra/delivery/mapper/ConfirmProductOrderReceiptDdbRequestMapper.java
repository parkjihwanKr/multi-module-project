package com.memecommerce.order.infra.delivery.mapper;

import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.infra.ddb.constants.OrderDdbExpressions;
import com.memecommerce.order.infra.ddb.constants.OrderDdbTokens;
import com.memecommerce.order.infra.ddb.schema.OrderDdbSchema;
import com.memecommerce.order.port.delivery.usecase.command.ConfirmProductOrderReceiptCommand;
import java.time.Instant;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.ReturnValuesOnConditionCheckFailure;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItem;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsRequest;
import software.amazon.awssdk.services.dynamodb.model.Update;

/** DynamoDB 요청 구성 전용. IO와 업무 정책을 수행하지 않는다. */
public final class ConfirmProductOrderReceiptDdbRequestMapper {
  private ConfirmProductOrderReceiptDdbRequestMapper() {}

  public static Update confirmOrderUpdate(
      ConfirmProductOrderReceiptCommand command,
      Instant confirmedAt,
      String configuredOrderTable) {
    return Update.builder()
        .tableName(configuredOrderTable)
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
            Map.ofEntries(
                Map.entry(OrderDdbTokens.VALUE_CONFIRMED, s(OrderStatus.CONFIRMED.getCode())),
                Map.entry(OrderDdbTokens.VALUE_COMPLETED, s(OrderStatus.COMPLETED.getCode())),
                Map.entry(OrderDdbTokens.VALUE_PAID, s(OrderStatus.PAID.getCode())),
                Map.entry(OrderDdbTokens.VALUE_ORDERED_SUB, s(command.orderedSub())),
                Map.entry(OrderDdbTokens.VALUE_PRODUCT, s("PRODUCT")),
                Map.entry(":lineOrder", s("ORDER")),
                Map.entry(OrderDdbTokens.VALUE_EMOJI, s("EMOJI")),
                Map.entry(OrderDdbTokens.VALUE_MEME_EMOJI, s("MEME_EMOJI")),
                Map.entry(OrderDdbTokens.VALUE_IDEMPOTENCY_KEY, s(command.idempotencyKey())),
                Map.entry(OrderDdbTokens.VALUE_UPDATED_AT, n(confirmedAt.toEpochMilli())),
                Map.entry(OrderDdbTokens.VALUE_VER_INCREMENT, n(1L))))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();
  }

  public static AttributeValue s(String value) {
    return AttributeValue.fromS(value);
  }

  public static AttributeValue n(long value) {
    return AttributeValue.fromN(Long.toString(value));
  }

  public static TransactWriteItemsRequest buildConfirmTransactWriteItems(
      String configuredOrderTable,
      ConfirmProductOrderReceiptCommand command,
      Instant confirmedAt) {
    return TransactWriteItemsRequest.builder()
              .transactItems(
                  TransactWriteItem.builder()
                      .update(confirmOrderUpdate(command, confirmedAt, configuredOrderTable))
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
