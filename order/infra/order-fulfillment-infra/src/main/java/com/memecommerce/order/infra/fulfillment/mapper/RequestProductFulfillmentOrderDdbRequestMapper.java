package com.memecommerce.order.infra.fulfillment.mapper;

import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.infra.ddb.constants.OrderDdbExpressions;
import com.memecommerce.order.infra.ddb.constants.OrderDdbTokens;
import com.memecommerce.order.infra.ddb.schema.OrderDdbSchema;
import com.memecommerce.order.port.fulfillment.usecase.command.RequestProductFulfillmentCommand;
import com.memecommerce.order.port.fulfillment.usecase.command.ShipProductOrderCommand;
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
public final class RequestProductFulfillmentOrderDdbRequestMapper {
  private RequestProductFulfillmentOrderDdbRequestMapper() {}
  private static final String OUTBOX_TYPE = OrderDdbSchema.OUTBOX_TYPE_FULFILLMENT_REQUESTED;

  public static Update requestOrderUpdate(
      RequestProductFulfillmentCommand command,
      Instant requestedAt,
      String configuredOrderTable) {
    return Update.builder()
        .tableName(configuredOrderTable)
        .key(Map.of(OrderDdbSchema.FIELD_ID, stringValue(command.orderId())))
        .updateExpression(
            OrderDdbExpressions.updateStatusWithOccurredAtAndIdempotency(
                OrderDdbTokens.VALUE_FULFILLMENT_REQUESTED, OrderDdbTokens.VALUE_UPDATED_AT))
        .conditionExpression(
            OrderDdbExpressions.conditionStatusAndItemOwner(OrderDdbTokens.VALUE_PAID))
        .expressionAttributeNames(
            Map.of(
                OrderDdbTokens.NAME_STATUS, OrderDdbSchema.FIELD_STATUS,
                OrderDdbTokens.NAME_UPDATED_AT, OrderDdbSchema.FIELD_UPDATED_AT,
                OrderDdbTokens.NAME_IDEMPOTENCY_KEY, OrderDdbSchema.FIELD_IDEMPOTENCY_KEY,
                OrderDdbTokens.NAME_VER, OrderDdbSchema.FIELD_VER,
                OrderDdbTokens.NAME_ITEM_OWNER_SUB, OrderDdbSchema.FIELD_ITEM_OWNER_SUB))
        .expressionAttributeValues(
            Map.of(
                OrderDdbTokens.VALUE_FULFILLMENT_REQUESTED,
                    stringValue(OrderStatus.FULFILLMENT_REQUESTED.getCode()),
                OrderDdbTokens.VALUE_PAID, stringValue(OrderStatus.PAID.getCode()),
                OrderDdbTokens.VALUE_ITEM_OWNER_SUB, stringValue(command.sellerSub()),
                OrderDdbTokens.VALUE_IDEMPOTENCY_KEY, stringValue(command.idempotencyKey()),
                OrderDdbTokens.VALUE_UPDATED_AT, numberValue(requestedAt.toEpochMilli()),
                OrderDdbTokens.VALUE_VER_INCREMENT, numberValue(1L)))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();
  }

  public static AttributeValue stringValue(String value) {
    return AttributeValue.fromS(value);
  }

  public static AttributeValue numberValue(long value) {
    return AttributeValue.fromN(Long.toString(value));
  }

  public static Update shipOrderUpdate(
      ShipProductOrderCommand command,
      Instant shippedAt,
      String configuredOrderTable) {
    return Update.builder()
        .tableName(configuredOrderTable)
        .key(Map.of(OrderDdbSchema.FIELD_ID, stringValue(command.getOrderId())))
        .updateExpression(
            OrderDdbExpressions.updateStatusWithOccurredAtAndIdempotency(
                OrderDdbTokens.VALUE_SHIPPING, OrderDdbTokens.VALUE_UPDATED_AT))
        .conditionExpression(
            OrderDdbExpressions.conditionStatusAndItemOwner(
                OrderDdbTokens.VALUE_FULFILLMENT_REQUESTED))
        .expressionAttributeNames(
            Map.of(
                OrderDdbTokens.NAME_STATUS, OrderDdbSchema.FIELD_STATUS,
                OrderDdbTokens.NAME_UPDATED_AT, OrderDdbSchema.FIELD_UPDATED_AT,
                OrderDdbTokens.NAME_IDEMPOTENCY_KEY, OrderDdbSchema.FIELD_IDEMPOTENCY_KEY,
                OrderDdbTokens.NAME_VER, OrderDdbSchema.FIELD_VER,
                OrderDdbTokens.NAME_ITEM_OWNER_SUB, OrderDdbSchema.FIELD_ITEM_OWNER_SUB))
        .expressionAttributeValues(
            Map.of(
                OrderDdbTokens.VALUE_SHIPPING, stringValue(OrderStatus.SHIPPING.getCode()),
                OrderDdbTokens.VALUE_FULFILLMENT_REQUESTED,
                    stringValue(OrderStatus.FULFILLMENT_REQUESTED.getCode()),
                OrderDdbTokens.VALUE_ITEM_OWNER_SUB, stringValue(command.getSellerSub()),
                OrderDdbTokens.VALUE_IDEMPOTENCY_KEY, stringValue(command.getIdempotencyKey()),
                OrderDdbTokens.VALUE_UPDATED_AT, numberValue(shippedAt.toEpochMilli()),
                OrderDdbTokens.VALUE_VER_INCREMENT, numberValue(1L)))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();
  }

  public static Put requestedOutboxPut(
      RequestProductFulfillmentCommand command,
      Order order,
      Instant requestedAt,
      String configuredOutboxTable) {
    String outboxId = OUTBOX_TYPE + OrderDdbSchema.OUTBOX_ID_DELIMITER + command.orderId();
    return Put.builder()
        .tableName(configuredOutboxTable)
        .item(outboxItem(outboxId, command, order, requestedAt))
        .conditionExpression(OrderDdbExpressions.CONDITION_ATTRIBUTE_NOT_EXISTS_ID_NAME)
        .expressionAttributeNames(Map.of(OrderDdbTokens.NAME_ID, OrderDdbSchema.OUTBOX_FIELD_ID))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();
  }

  public static Map<String, AttributeValue> outboxItem(
      String outboxId,
      RequestProductFulfillmentCommand command,
      Order order,
      Instant requestedAt) {
    Map<String, AttributeValue> item = new HashMap<>();
    item.put(OrderDdbSchema.OUTBOX_FIELD_ID, stringValue(outboxId));
    item.put(OrderDdbSchema.OUTBOX_FIELD_ORDER_ID, stringValue(order.getId()));
    item.put(OrderDdbSchema.OUTBOX_FIELD_ORDER_TYPE, stringValue(order.getOrderType().getCode()));
    item.put(OrderDdbSchema.OUTBOX_FIELD_TARGET_ID, stringValue(order.getTargetId()));
    item.put(OrderDdbSchema.OUTBOX_FIELD_QTY, numberValue(order.getQuantity()));
    item.put(OrderDdbSchema.OUTBOX_FIELD_ORDERED_SUB, stringValue(order.getOrderedSub()));
    item.put(OrderDdbSchema.OUTBOX_FIELD_IDEMPOTENCY_KEY, stringValue(command.idempotencyKey()));
    item.put(OrderDdbSchema.OUTBOX_FIELD_TYPE, stringValue(OUTBOX_TYPE));
    item.put(OrderDdbSchema.OUTBOX_FIELD_STATUS, stringValue(OrderDdbSchema.OUTBOX_STATUS_PENDING));
    item.put(OrderDdbSchema.OUTBOX_FIELD_RETRY_COUNT, numberValue(0L));
    item.put(OrderDdbSchema.OUTBOX_FIELD_CREATED_AT, numberValue(requestedAt.toEpochMilli()));
    item.put(OrderDdbSchema.OUTBOX_FIELD_UPDATED_AT, numberValue(requestedAt.toEpochMilli()));
    return item;
  }

  public static Put shippedOutboxPut(
      ShipProductOrderCommand command,
      Order order,
      Instant shippedAt,
      String configuredOutboxTable) {
    String outboxType = OrderDdbSchema.OUTBOX_TYPE_SHIPPED;
    String outboxId = outboxType + OrderDdbSchema.OUTBOX_ID_DELIMITER + command.getOrderId();
    return Put.builder()
        .tableName(configuredOutboxTable)
        .item(outboxItem(outboxId, command.getIdempotencyKey(), order, outboxType, shippedAt))
        .conditionExpression(OrderDdbExpressions.CONDITION_ATTRIBUTE_NOT_EXISTS_ID_NAME)
        .expressionAttributeNames(Map.of(OrderDdbTokens.NAME_ID, OrderDdbSchema.OUTBOX_FIELD_ID))
        .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        .build();
  }

  public static Map<String, AttributeValue> outboxItem(
      String outboxId,
      String idempotencyKey,
      Order order,
      String outboxType,
      Instant occurredAt) {
    Map<String, AttributeValue> item = new HashMap<>();
    item.put(OrderDdbSchema.OUTBOX_FIELD_ID, stringValue(outboxId));
    item.put(OrderDdbSchema.OUTBOX_FIELD_ORDER_ID, stringValue(order.getId()));
    item.put(OrderDdbSchema.OUTBOX_FIELD_ORDER_TYPE, stringValue(order.getOrderType().getCode()));
    item.put(OrderDdbSchema.OUTBOX_FIELD_TARGET_ID, stringValue(order.getTargetId()));
    item.put(OrderDdbSchema.OUTBOX_FIELD_QTY, numberValue(order.getQuantity()));
    item.put(OrderDdbSchema.OUTBOX_FIELD_ORDERED_SUB, stringValue(order.getOrderedSub()));
    item.put(OrderDdbSchema.OUTBOX_FIELD_IDEMPOTENCY_KEY, stringValue(idempotencyKey));
    item.put(OrderDdbSchema.OUTBOX_FIELD_TYPE, stringValue(outboxType));
    item.put(OrderDdbSchema.OUTBOX_FIELD_STATUS, stringValue(OrderDdbSchema.OUTBOX_STATUS_PENDING));
    item.put(OrderDdbSchema.OUTBOX_FIELD_RETRY_COUNT, numberValue(0L));
    item.put(OrderDdbSchema.OUTBOX_FIELD_CREATED_AT, numberValue(occurredAt.toEpochMilli()));
    item.put(OrderDdbSchema.OUTBOX_FIELD_UPDATED_AT, numberValue(occurredAt.toEpochMilli()));
    return item;
  }

  public static TransactWriteItemsRequest buildRequestTransactWriteItems(
      String configuredOrderTable,
      RequestProductFulfillmentCommand command,
      Instant requestedAt,
      String configuredOutboxTable,
      Order before) {
    return TransactWriteItemsRequest.builder()
              .transactItems(
                  TransactWriteItem.builder()
                      .update(requestOrderUpdate(command, requestedAt, configuredOrderTable))
                      .build(),
                  TransactWriteItem.builder()
                      .put(requestedOutboxPut(command, before, requestedAt, configuredOutboxTable))
                      .build())
              .build();
  }

  public static TransactWriteItemsRequest buildShipTransactWriteItems(
      String configuredOrderTable,
      ShipProductOrderCommand command,
      Instant shippedAt,
      String configuredOutboxTable,
      Order before) {
    return TransactWriteItemsRequest.builder()
              .transactItems(
                  TransactWriteItem.builder().update(shipOrderUpdate(command, shippedAt, configuredOrderTable)).build(),
                  TransactWriteItem.builder()
                      .put(shippedOutboxPut(command, before, shippedAt, configuredOutboxTable))
                      .build())
              .build();
  }

  public static GetItemRequest buildGetByIdGetItem(String configuredOrderTable, String orderId) {
    return GetItemRequest.builder()
                    .tableName(configuredOrderTable)
                    .key(Map.of(OrderDdbSchema.FIELD_ID, stringValue(orderId)))
                    .consistentRead(true)
                    .build();
  }
}
