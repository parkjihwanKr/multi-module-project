package com.memecommerce.order.infra.create.repository;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.infra.create.mapper.CreateOrderOutboxCompensateDdbRequestMapper;
import com.memecommerce.order.infra.ddb.outbox.OrderOutboxType;
import com.memecommerce.order.infra.ddb.schema.OrderDdbSchema;
import com.memecommerce.order.port.create.compensate.command.CreateOrderOutboxPrepareCompensateCommand;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;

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
    payload.put(OrderDdbSchema.FIELD_ID, outboxId);
    payload.put(OrderDdbSchema.FIELD_TYPE, OrderOutboxType.TYPE_PREPARE_COMPENSATE.getCode());
    payload.put(OrderDdbSchema.FIELD_STATUS, OrderDdbSchema.OUTBOX_STATUS_PENDING);
    payload.put(OrderDdbSchema.FIELD_ORDER_ID, req.getOrderId());
    payload.put(OrderDdbSchema.FIELD_IDEMPOTENCY_KEY, req.getIdempotencyKey());
    payload.put(OrderDdbSchema.FIELD_TARGET_ID, req.getTargetId());
    payload.put(OrderDdbSchema.FIELD_ORDERED_SUB, req.getOrderedSub());
    payload.put(OrderDdbSchema.FIELD_RESERVED_QTY, req.getReservedQty());
    payload.put(OrderDdbSchema.FIELD_PREPARE_MODE, req.getPrepareMode());
    payload.put(OrderDdbSchema.FIELD_INVENTORY_ACTION, req.getInventoryAction());
    payload.put(OrderDdbSchema.FIELD_INVENTORY_APPLIED, req.isInventoryApplied());
    payload.put(OrderDdbSchema.FIELD_APPLIED_DELTA, req.getAppliedDelta());
    payload.put(OrderDdbSchema.FIELD_INV_ROLLBACK_FAILED, req.isInvRollbackFailed());
    payload.put(OrderDdbSchema.FIELD_HOLD_DONE, req.isHoldDone());
    payload.put(OrderDdbSchema.FIELD_HOLD_ROLLBACK_FAILED, req.isHoldRollbackFailed());
    payload.put(OrderDdbSchema.FIELD_CREATED_AT, now.toEpochMilli());

    putOutbox(
        outboxId,
        req.getOrderId(),
        req.getIdempotencyKey(),
        OrderOutboxType.TYPE_PREPARE_COMPENSATE.getCode(),
        payload,
        now);
  }

  private void putOutbox(
      String outboxId,
      String orderId,
      String idempotencyKey,
      String type,
      Map<String, Object> payload,
      Instant now) {
    Map<String, AttributeValue> item = new LinkedHashMap<>();
    item.put(OrderDdbSchema.OUTBOX_FIELD_ID, CreateOrderOutboxCompensateDdbRequestMapper.s(outboxId));
    item.put(OrderDdbSchema.OUTBOX_FIELD_ORDER_ID, CreateOrderOutboxCompensateDdbRequestMapper.s(orderId));
    item.put(OrderDdbSchema.OUTBOX_FIELD_IDEMPOTENCY_KEY, CreateOrderOutboxCompensateDdbRequestMapper.s(idempotencyKey));
    item.put(OrderDdbSchema.OUTBOX_FIELD_TYPE, CreateOrderOutboxCompensateDdbRequestMapper.s(type));
    item.put(OrderDdbSchema.OUTBOX_FIELD_STATUS, CreateOrderOutboxCompensateDdbRequestMapper.s(OrderDdbSchema.OUTBOX_STATUS_PENDING));
    item.put(OrderDdbSchema.OUTBOX_FIELD_PAYLOAD, CreateOrderOutboxCompensateDdbRequestMapper.s(payloadJson(payload)));
    item.put(OrderDdbSchema.OUTBOX_FIELD_RETRY_COUNT, CreateOrderOutboxCompensateDdbRequestMapper.n(0L));
    item.put(OrderDdbSchema.OUTBOX_FIELD_CREATED_AT, CreateOrderOutboxCompensateDdbRequestMapper.n(now.toEpochMilli()));
    item.put(OrderDdbSchema.OUTBOX_FIELD_UPDATED_AT, CreateOrderOutboxCompensateDdbRequestMapper.n(now.toEpochMilli()));

    try {
      dynamoDbClient.putItem(
          CreateOrderOutboxCompensateDdbRequestMapper.buildPutOutboxPutItem(this.orderOutboxTable, item));
    } catch (ConditionalCheckFailedException ignored) {
      // 동일 보상 outbox가 이미 있으면 재시도 상황으로 보고 멱등 처리한다.
    }
  }

  private String payloadJson(Map<String, Object> payload) {
    try {
      return objectMapper.writeValueAsString(payload);
    } catch (Exception e) {
      throw OrderCustomException.operationFailed("주문 보상 outbox payload 직렬화에 실패했습니다.", e);
    }
  }

}
