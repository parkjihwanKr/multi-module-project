package com.memecommerce.promotion.infra.export.repository;

import com.memecommerce.promotion.infra.ddb.constants.PromotionOutboxDdbExpressions;
import com.memecommerce.promotion.infra.ddb.schema.PromotionOutboxDdbSchema;
import com.memecommerce.promotion.port.export.usecase.command.PutPaymentConfirmedPromotionOutboxCommand;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;

public class PromotionOutboxOutboundDdbAdapterV1 {
  private final DynamoDbClient dynamoDbClient;
  private final String promotionTable;
  private final String outboxTable;

  public PromotionOutboxOutboundDdbAdapterV1(DynamoDbClient dynamoDbClient, String promotionTable,
      String outboxTable) {
    this.dynamoDbClient = dynamoDbClient;
    this.promotionTable = promotionTable;
    this.outboxTable = outboxTable;
  }

  public void confirmPayment(PutPaymentConfirmedPromotionOutboxCommand command, Instant now) {
    PutItemRequest request = PutItemRequest.builder()
        .tableName(outboxTable)
        .item(paymentConfirmedOutboxItem(command, now))
        .conditionExpression(PromotionOutboxDdbExpressions.conditionAttributeNotExistsId())
        .expressionAttributeNames(PromotionOutboxDdbExpressions.namesForId())
        .build();

    try {
      dynamoDbClient.putItem(request);
    } catch (ConditionalCheckFailedException ignored) {
      return;
    }
  }

  private static Map<String, AttributeValue> paymentConfirmedOutboxItem(
      PutPaymentConfirmedPromotionOutboxCommand command, Instant now) {
    String outboxId = paymentConfirmedOutboxId(command);
    Map<String, AttributeValue> item = new HashMap<>();
    item.put(PromotionOutboxDdbSchema.FIELD_ID, s(outboxId));
    item.put(PromotionOutboxDdbSchema.FIELD_TYPE, s(PromotionOutboxDdbSchema.TYPE_PAYMENT_CONFIRMED));
    item.put(PromotionOutboxDdbSchema.FIELD_STATUS, s(PromotionOutboxDdbSchema.STATUS_PENDING));
    item.put(PromotionOutboxDdbSchema.FIELD_ORDER_ID, s(command.getOrderId()));
    item.put(PromotionOutboxDdbSchema.FIELD_PROMOTION_ID, s(command.getTargetId()));
    item.put(PromotionOutboxDdbSchema.FIELD_ORDERED_SUB, s(command.getOrderedSub()));
    item.put(PromotionOutboxDdbSchema.FIELD_IDEMPOTENCY_KEY, s(command.getIdempotencyKey()));
    item.put(PromotionOutboxDdbSchema.FIELD_QUANTITY, n(command.getProductQty()));
    item.put(PromotionOutboxDdbSchema.FIELD_PAYLOAD, s(paymentConfirmedPayload(command, outboxId, now)));
    item.put(PromotionOutboxDdbSchema.FIELD_CREATED_AT, n(now.toEpochMilli()));
    item.put(PromotionOutboxDdbSchema.FIELD_UPDATED_AT, n(now.toEpochMilli()));
    item.put(PromotionOutboxDdbSchema.FIELD_LAST_ERROR, s(PromotionOutboxDdbSchema.EMPTY));
    return item;
  }

  private static String paymentConfirmedOutboxId(PutPaymentConfirmedPromotionOutboxCommand command) {
    return PromotionOutboxDdbSchema.TYPE_PAYMENT_CONFIRMED
        + "#"
        + command.getTargetId()
        + "#"
        + command.getPaymentId();
  }

  private static String paymentConfirmedPayload(
      PutPaymentConfirmedPromotionOutboxCommand command, String outboxId, Instant now) {
    return "{"
        + jsonField(PromotionOutboxDdbSchema.FIELD_ID, outboxId) + ","
        + jsonField(PromotionOutboxDdbSchema.FIELD_TYPE, PromotionOutboxDdbSchema.TYPE_PAYMENT_CONFIRMED) + ","
        + jsonField(PromotionOutboxDdbSchema.FIELD_STATUS, PromotionOutboxDdbSchema.STATUS_PENDING) + ","
        + jsonField("nextStatus", command.getNextStatus()) + ","
        + jsonField(PromotionOutboxDdbSchema.FIELD_ORDER_ID, command.getOrderId()) + ","
        + jsonField(PromotionOutboxDdbSchema.FIELD_PROMOTION_ID, command.getTargetId()) + ","
        + jsonField(PromotionOutboxDdbSchema.FIELD_ORDERED_SUB, command.getOrderedSub()) + ","
        + jsonField(PromotionOutboxDdbSchema.FIELD_IDEMPOTENCY_KEY, command.getIdempotencyKey()) + ","
        + jsonField("paymentId", command.getPaymentId()) + ","
        + jsonField("paymentKey", command.getPaymentKey()) + ","
        + jsonNumberField("amount", command.getAmount()) + ","
        + jsonField("currency", command.getCurrency()) + ","
        + jsonNumberField(PromotionOutboxDdbSchema.FIELD_CREATED_AT, now.toEpochMilli())
        + "}";
  }

  private static AttributeValue s(String value) {
    return AttributeValue.fromS(value == null ? PromotionOutboxDdbSchema.EMPTY : value);
  }

  private static AttributeValue n(long value) {
    return AttributeValue.fromN(Long.toString(value));
  }

  private static String jsonField(String name, String value) {
    return "\"" + jsonEscape(name) + "\":\"" + jsonEscape(value) + "\"";
  }

  private static String jsonNumberField(String name, long value) {
    return "\"" + jsonEscape(name) + "\":" + value;
  }

  private static String jsonEscape(String value) {
    if (value == null) return PromotionOutboxDdbSchema.EMPTY;
    return value
        .replace("\\", "\\\\")
        .replace("\"", "\\\"")
        .replace("\n", "\\n")
        .replace("\r", "\\r")
        .replace("\t", "\\t");
  }
}
