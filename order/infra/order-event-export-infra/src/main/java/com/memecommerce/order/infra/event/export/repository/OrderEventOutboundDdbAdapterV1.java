package com.memecommerce.order.infra.event.export.repository;

import com.memecommerce.order.domain.entity.OrderType;
import com.memecommerce.order.export.event.usecase.command.PutPaymentConfirmedOrderOutboxCommand;
import com.memecommerce.order.infra.ddb.schema.OrderDdbSchema;
import com.memecommerce.order.infra.ddb.supoort.OrderRepositorySupport;
import com.memecommerce.order.infra.event.export.constants.OrderOutboxOutboundDdbExpressions;
import com.memecommerce.order.infra.event.export.constants.OrderOutboxOutboundDdbTokens;
import com.memecommerce.order.infra.event.export.validator.OrderOutboxOutboundValidator;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;

public class OrderEventOutboundDdbAdapterV1 {

  private final DynamoDbClient dynamoDbClient;
  private final String outboxTable;
  private final OrderOutboxOutboundValidator validator;
  public OrderEventOutboundDdbAdapterV1(
      DynamoDbClient dynamoDbClient, String outboxTable, OrderOutboxOutboundValidator validator) {
    this.dynamoDbClient = OrderRepositorySupport.requireDynamoDbClient(dynamoDbClient);
    this.outboxTable = OrderRepositorySupport.requireTable(outboxTable);
    this.validator = validator;
  }

  public void putOutboxRequested(PutPaymentConfirmedOrderOutboxCommand command, Instant now) {
    validator.validatePaymentConfirmedOutbox(command, now);

    PutItemRequest put = PutItemRequest.builder()
        .tableName(outboxTable)
        .item(paymentConfirmedOutboxItem(command, now))
        .conditionExpression(OrderOutboxOutboundDdbExpressions.CONDITION_ATTRIBUTE_NOT_EXISTS_ID_NAME)
        .expressionAttributeNames(Map.of(OrderOutboxOutboundDdbTokens.NAME_ID, OrderDdbSchema.OUTBOX_FIELD_ID))
        .build();

    try {
      dynamoDbClient.putItem(put);
    } catch (ConditionalCheckFailedException ccfe) {
      return;
    }
  }

  public static Map<String, AttributeValue> paymentConfirmedOutboxItem(
      PutPaymentConfirmedOrderOutboxCommand command, Instant now) {
    String outboxId = paymentConfirmedOutboxId(command);
    Map<String, AttributeValue> item = new HashMap<>();
    item.put(OrderDdbSchema.OUTBOX_FIELD_ID, s(outboxId));
    item.put(OrderDdbSchema.OUTBOX_FIELD_ORDER_ID, s(command.getOrderId()));
    item.put(OrderDdbSchema.OUTBOX_FIELD_ORDER_TYPE, s(OrderType.PRODUCT.getCode()));
    item.put(OrderDdbSchema.OUTBOX_FIELD_TARGET_ID, s(command.getTargetId()));
    item.put(OrderDdbSchema.OUTBOX_FIELD_QTY, n(command.getProductQty()));
    item.put(OrderDdbSchema.OUTBOX_FIELD_ORDERED_SUB, s(command.getOrderedSub()));
    item.put(OrderDdbSchema.OUTBOX_FIELD_IDEMPOTENCY_KEY, s(command.getIdempotencyKey()));
    item.put(OrderDdbSchema.OUTBOX_FIELD_PAYMENT_ID, s(command.getPaymentId()));
    item.put(OrderDdbSchema.OUTBOX_FIELD_PAYMENT_KEY, s(command.getPaymentKey()));
    item.put(OrderDdbSchema.OUTBOX_FIELD_AMOUNT, n(command.getAmount()));
    item.put(OrderDdbSchema.OUTBOX_FIELD_CURRENCY, s(command.getCurrency()));
    item.put(OrderDdbSchema.OUTBOX_FIELD_TYPE, s(OrderDdbSchema.OUTBOX_TYPE_PAYMENT_CONFIRMED));
    item.put(OrderDdbSchema.OUTBOX_FIELD_STATUS, s(OrderDdbSchema.OUTBOX_STATUS_PENDING));
    item.put(OrderDdbSchema.OUTBOX_FIELD_NEXT_STATUS, s(command.getNextStatus()));
    item.put(OrderDdbSchema.OUTBOX_FIELD_PAYLOAD, s(paymentConfirmedPayload(command, outboxId, now)));
    item.put(OrderDdbSchema.OUTBOX_FIELD_CREATED_AT, n(now.toEpochMilli()));
    item.put(OrderDdbSchema.OUTBOX_FIELD_UPDATED_AT, n(now.toEpochMilli()));
    item.put(OrderDdbSchema.OUTBOX_FIELD_LAST_ERROR, s(OrderDdbSchema.EMPTY));
    return item;
  }

  private static String paymentConfirmedOutboxId(PutPaymentConfirmedOrderOutboxCommand command) {
    return OrderDdbSchema.OUTBOX_TYPE_PAYMENT_CONFIRMED
        + OrderDdbSchema.OUTBOX_ID_DELIMITER
        + command.getOrderId()
        + OrderDdbSchema.OUTBOX_ID_DELIMITER
        + command.getPaymentId();
  }

  private static String paymentConfirmedPayload(
      PutPaymentConfirmedOrderOutboxCommand command, String outboxId, Instant now) {
    return "{"
        + jsonField(OrderDdbSchema.OUTBOX_FIELD_ID, outboxId) + ","
        + jsonField(OrderDdbSchema.OUTBOX_FIELD_TYPE, OrderDdbSchema.OUTBOX_TYPE_PAYMENT_CONFIRMED) + ","
        + jsonField(OrderDdbSchema.OUTBOX_FIELD_STATUS, OrderDdbSchema.OUTBOX_STATUS_PENDING) + ","
        + jsonField(OrderDdbSchema.OUTBOX_FIELD_NEXT_STATUS, command.getNextStatus()) + ","
        + jsonField(OrderDdbSchema.OUTBOX_FIELD_ORDER_ID, command.getOrderId()) + ","
        + jsonField(OrderDdbSchema.OUTBOX_FIELD_ORDER_TYPE, OrderType.PRODUCT.getCode()) + ","
        + jsonField(OrderDdbSchema.OUTBOX_FIELD_IDEMPOTENCY_KEY, command.getIdempotencyKey()) + ","
        + jsonField(OrderDdbSchema.OUTBOX_FIELD_TARGET_ID, command.getTargetId()) + ","
        + jsonField(OrderDdbSchema.OUTBOX_FIELD_ORDERED_SUB, command.getOrderedSub()) + ","
        + jsonField(OrderDdbSchema.OUTBOX_FIELD_PAYMENT_ID, command.getPaymentId()) + ","
        + jsonField(OrderDdbSchema.OUTBOX_FIELD_PAYMENT_KEY, command.getPaymentKey()) + ","
        + jsonNumberField(OrderDdbSchema.OUTBOX_FIELD_QTY, command.getProductQty()) + ","
        + jsonNumberField(OrderDdbSchema.OUTBOX_FIELD_AMOUNT, command.getAmount()) + ","
        + jsonField(OrderDdbSchema.OUTBOX_FIELD_CURRENCY, command.getCurrency()) + ","
        + jsonNumberField(OrderDdbSchema.OUTBOX_FIELD_CREATED_AT, now.toEpochMilli())
        + "}";
  }

  private static AttributeValue s(String value) {
    return AttributeValue.builder().s(value).build();
  }

  private static AttributeValue n(long value) {
    return AttributeValue.builder().n(Long.toString(value)).build();
  }

  private static String jsonField(String name, String value) {
    return "\"" + jsonEscape(name) + "\":\"" + jsonEscape(value) + "\"";
  }

  private static String jsonNumberField(String name, long value) {
    return "\"" + jsonEscape(name) + "\":" + value;
  }

  private static String jsonEscape(String value) {
    if (value == null) return OrderDdbSchema.EMPTY;
    return value
        .replace("\\", "\\\\")
        .replace("\"", "\\\"")
        .replace("\n", "\\n")
        .replace("\r", "\\r")
        .replace("\t", "\\t");
  }
}
