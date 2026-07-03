package com.memecommerce.order.infra.create.repository;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.order.infra.ddb.outbox.OrderOutboxType;
import com.memecommerce.order.infra.ddb.schema.OrderDdbSchema;
import com.memecommerce.order.port.create.compensate.command.CreateOrderOutboxPrepareCompensateCommand;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;

public class CreateOrderOutboxCompensateDdbAdapterV1 {
  private final ObjectMapper objectMapper;
  private final DynamoDbClient dynamoDbClient;
  private final String orderOutboxTable;

  public CreateOrderOutboxCompensateDdbAdapterV1(
      ObjectMapper objectMapper, DynamoDbClient dynamoDbClient, String orderOutboxTable) {
    this.objectMapper = objectMapper;
    this.dynamoDbClient = dynamoDbClient;
    this.orderOutboxTable = orderOutboxTable;
  }

  public void request(CreateOrderOutboxPrepareCompensateCommand req, Instant now) {
    String outboxId = OrderOutboxType.TYPE_PREPARE_COMPENSATE.getCode() + "#" + req.getOrderId();

    Map<String, Object> payload = new LinkedHashMap<>();
    payload.put("id", outboxId);
    payload.put("type", OrderOutboxType.TYPE_PREPARE_COMPENSATE.getCode());
    payload.put("status", OrderDdbSchema.OUTBOX_STATUS_PENDING);
    payload.put("orderId", req.getOrderId());
    payload.put("idempotencyKey", req.getIdempotencyKey());
    payload.put("targetId", req.getTargetId());
    payload.put("orderedSub", req.getOrderedSub());
    payload.put("reservedQty", req.getReservedQty());
    payload.put("prepareMode", req.getPrepareMode());
    payload.put("inventoryAction", req.getInventoryAction());
    payload.put("inventoryApplied", req.isInventoryApplied());
    payload.put("appliedDelta", req.getAppliedDelta());
    payload.put("invRollbackFailed", req.isInvRollbackFailed());
    payload.put("holdDone", req.isHoldDone());
    payload.put("holdRollbackFailed", req.isHoldRollbackFailed());
    payload.put("createdAt", now.toEpochMilli());

    putOutbox(outboxId, req.getOrderId(), req.getIdempotencyKey(),
        OrderOutboxType.TYPE_PREPARE_COMPENSATE.getCode(), payload, now);
  }

  private void putOutbox(
      String outboxId,
      String orderId,
      String idempotencyKey,
      String type,
      Map<String, Object> payload,
      Instant now) {
    Map<String, AttributeValue> item = new LinkedHashMap<>();
    item.put(OrderDdbSchema.OUTBOX_FIELD_ID, s(outboxId));
    item.put(OrderDdbSchema.OUTBOX_FIELD_ORDER_ID, s(orderId));
    item.put(OrderDdbSchema.OUTBOX_FIELD_IDEMPOTENCY_KEY, s(idempotencyKey));
    item.put(OrderDdbSchema.OUTBOX_FIELD_TYPE, s(type));
    item.put(OrderDdbSchema.OUTBOX_FIELD_STATUS, s(OrderDdbSchema.OUTBOX_STATUS_PENDING));
    item.put(OrderDdbSchema.OUTBOX_FIELD_PAYLOAD, s(payloadJson(payload)));
    item.put(OrderDdbSchema.OUTBOX_FIELD_RETRY_COUNT, n(0L));
    item.put(OrderDdbSchema.OUTBOX_FIELD_CREATED_AT, n(now.toEpochMilli()));
    item.put(OrderDdbSchema.OUTBOX_FIELD_UPDATED_AT, n(now.toEpochMilli()));

    try {
      dynamoDbClient.putItem(
          PutItemRequest.builder()
              .tableName(orderOutboxTable)
              .item(item)
              .conditionExpression("attribute_not_exists(#id)")
              .expressionAttributeNames(Map.of("#id", OrderDdbSchema.OUTBOX_FIELD_ID))
              .build());
    } catch (ConditionalCheckFailedException ignored) {
      // 동일 보상 outbox가 이미 있으면 재시도 상황으로 보고 멱등 처리한다.
    }
  }

  private String payloadJson(Map<String, Object> payload) {
    try {
      return objectMapper.writeValueAsString(payload);
    } catch (Exception e) {
      throw new IllegalStateException("주문 보상 outbox payload 직렬화에 실패했습니다.", e);
    }
  }

  private static AttributeValue s(String value) {
    return AttributeValue.fromS(value);
  }

  private static AttributeValue n(long value) {
    return AttributeValue.fromN(Long.toString(value));
  }
}
