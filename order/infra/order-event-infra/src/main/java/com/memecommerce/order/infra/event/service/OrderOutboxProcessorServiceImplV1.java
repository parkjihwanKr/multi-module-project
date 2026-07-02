package com.memecommerce.order.infra.event.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.infra.ddb.outbox.OrderOutboxStatus;
import com.memecommerce.order.infra.ddb.outbox.OrderOutboxType;
import com.memecommerce.order.infra.event.mapper.OrderMapAttr;
import com.memecommerce.order.infra.event.repository.OrderEventDdbAdapterV1;
import com.memecommerce.order.port.event.service.OrderOutboxProcessorServiceV1;
import com.memecommerce.order.port.event.usecase.command.ConsumeOrderOutboxCommand;
import com.memecommerce.order.port.event.usecase.message.OrderOutboxConsumeMessage;
import com.memecommerce.order.port.event.usecase.command.PublishOrderOutboxToQueueCommand;
import com.memecommerce.order.port.event.usecase.record.OrderOutboxStreamRecord;
import com.memecommerce.order.port.event.usecase.result.ConsumeOrderOutboxMessageResult;
import com.memecommerce.platform.aws.sqs.SqsEventPublisher;
import com.memecommerce.platform.aws.sqs.SqsPublishTargets;
import java.time.Clock;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class OrderOutboxProcessorServiceImplV1 implements OrderOutboxProcessorServiceV1 {

  private final Clock clock;
  private final String queueUrl;
  private final SqsEventPublisher publisher;
  private final ObjectMapper om;
  private final OrderEventDdbAdapterV1 adapter;
  private static final TypeReference<Map<String, Object>> MAP_REF2 = new TypeReference<>() {};

  @Override
  public void publishToQueue(PublishOrderOutboxToQueueCommand cmd) {
    if (cmd == null || cmd.records() == null || cmd.records().isEmpty())
      return;

    for (OrderOutboxStreamRecord r : cmd.records()) {
      if (r == null)
        continue;

      String id = r.id();
      String orderId = r.orderId();
      String type = r.type();
      String status = r.status();

      if (OrderMapAttr.isBlank(id) || OrderMapAttr.isBlank(orderId)
          || OrderMapAttr.isBlank(type) || OrderMapAttr.isBlank(status))
        continue;

      try {
        OrderOutboxType.fromCode(type);
      } catch (Exception ignore) {
        continue;
      }

      OrderOutboxStatus st;
      try {
        st = OrderOutboxStatus.from(status);
      } catch (Exception ignore) {
        continue;
      }
      if (st != OrderOutboxStatus.PENDING)
        continue;

      // 
      Map<String, Object> payload = r.payload();
      if (payload == null)
        payload = Map.of(
            "id", id, "orderId", orderId,
            "type", type, "status", status);

      String groupId = SqsPublishTargets.group(type, orderId);
      String dedupId = SqsPublishTargets.dedup(id);

      publisher.publish(queueUrl, payload, groupId, dedupId);

      adapter.markOutboxPublished(id, Instant.now(clock));
    }
  }

  @Override
  public void consume(ConsumeOrderOutboxCommand cmd) {
    if (cmd == null || cmd.messages() == null || cmd.messages().isEmpty())
      return;

    for (OrderOutboxConsumeMessage msg : cmd.messages()) {
      if (msg == null) continue;

      Map<String, Object> envelope = msg.envelope();
      if (envelope == null || envelope.isEmpty()) continue;

      String type = OrderMapAttr.asString(envelope.get("type"));
      String id = OrderMapAttr.asString(envelope.get("id"));
      String orderId = OrderMapAttr.asString(envelope.get("orderId"));

      if (OrderMapAttr.isBlank(type) || OrderMapAttr.isBlank(id) || OrderMapAttr.isBlank(orderId)) {
        if (!OrderMapAttr.isBlank(id)) {
          adapter.markOutboxFailed(id, "Invalid envelope fields", Instant.now(clock));
        }
        continue;
      }

      try {
        Map<String, Object> payload = envelope;

        Object rawPayload = envelope.get("payload");
        if (rawPayload instanceof String payloadJson && !payloadJson.isBlank()) {
          Map<String, Object> inner = om.readValue(payloadJson, MAP_REF2);
          payload = new HashMap<>(envelope);
          if (inner != null) payload.putAll(inner);
        } else if (rawPayload instanceof Map<?, ?> payloadMap) {
          // 
          payload = new HashMap<>(envelope);
          for (Map.Entry<?, ?> e : payloadMap.entrySet()) {
            if (e.getKey() != null) payload.put(String.valueOf(e.getKey()), e.getValue());
          }
        }

        // 
        checkTypeAndProcessing(type, payload);

        // 
        // adapter.markOutboxDone(id);

      } catch (Exception ex) {
        adapter.markOutboxFailed(id,
            ex.getClass().getSimpleName() + ": " + ex.getMessage(), Instant.now(clock));
        throw new RuntimeException(ex);
      }
    }
  }

  @Override
  public boolean tryMarkProcessing(String outboxId) {
    return adapter.tryMarkOutboxProcessing(outboxId, Instant.now(clock));
  }

  @Override
  public void markDone(String outboxId) {
    adapter.markOutboxDone(outboxId, Instant.now(clock));
  }

  @Override
  public void markFailed(String outboxId, String reason) {
    adapter.markOutboxFailed(outboxId, reason, Instant.now(clock));
  }

  @Override
  public ConsumeOrderOutboxMessageResult convertToMessageResult(
      OrderOutboxConsumeMessage message) {
    Map<String, Object> payload = normalizePayload(message.envelope());

    // 
    String outboxId = OrderMapAttr.s(payload, "id");
    String orderId = OrderMapAttr.s(payload, "orderId");
    String targetId = targetId(payload);
    String type = OrderMapAttr.s(payload, "type");

    return ConsumeOrderOutboxMessageResult.builder()
        .outboxId(outboxId)
        .orderId(orderId)
        .targetType(OrderMapAttr.s(payload, "targetType"))
        .targetId(targetId)
        .type(type)
        .nextStatus(OrderMapAttr.s(payload, "nextStatus"))
        .idempotencyKey(OrderMapAttr.s(payload, "idempotencyKey"))
        .orderedSub(OrderMapAttr.s(payload, "orderedSub"))
        .reasonCode(OrderMapAttr.s(payload, "reasonCode"))
        .reservedQty(readQuantity(payload))
        .inventoryAction(OrderMapAttr.s(payload, "inventoryAction"))
        .appliedDelta(OrderMapAttr.lng(payload, "appliedDelta"))
        .invRollbackFailed(OrderMapAttr.bool(payload, "invRollbackFailed"))
        .holdRollbackFailed(OrderMapAttr.bool(payload, "holdRollbackFailed"))
        .build();
  }

  private Long readQuantity(Map<String, Object> payload) {
    long reservedQty = OrderMapAttr.lng(payload, "reservedQty");
    if (reservedQty > 0L) return reservedQty;
    long qty = OrderMapAttr.lng(payload, "qty");
    if (qty > 0L) return qty;
    long quantity = OrderMapAttr.lng(payload, "quantity");
    if (quantity > 0L) return quantity;
    long productQty = OrderMapAttr.lng(payload, "productQty");
    return productQty > 0L ? productQty : null;
  }

  private Map<String, Object> normalizePayload(Map<String, Object> envelope) {
    if (envelope == null) {
      return Map.of();
    }

    Map<String, Object> payload = envelope;
    Object rawPayload = envelope.get("payload");
    try {
      if (rawPayload instanceof String payloadJson && !payloadJson.isBlank()) {
        Map<String, Object> inner = om.readValue(payloadJson, MAP_REF2);
        payload = new HashMap<>(envelope);
        if (inner != null) payload.putAll(inner);
      } else if (rawPayload instanceof Map<?, ?> payloadMap) {
        payload = new HashMap<>(envelope);
        for (Map.Entry<?, ?> e : payloadMap.entrySet()) {
          if (e.getKey() != null) payload.put(String.valueOf(e.getKey()), e.getValue());
        }
      }
    } catch (Exception e) {
      throw new RuntimeException("Failed to parse payload JSON", e);
    }
    return payload;
  }

  private void checkTypeAndProcessing(String type, Map<String, Object> payload) {
    switch (OrderOutboxType.fromCode(type)) {
      case TYPE_PREPARE_COMPENSATE -> handlePrepareCompensate(payload);
      case TYPE_REFUND_REQUESTED -> handleRefund(payload);
      case TYPE_STATUS_REQUESTED -> {}
      default -> throw new OrderCustomException(OrderExceptionCode.NOT_EXIST_OUTBOX_ORDER_TYPE);
    }
  }

  private void handlePrepareCompensate(Map<String, Object> payload) {
    String outboxId = OrderMapAttr.s(payload, "id");
    String orderId = OrderMapAttr.s(payload, "orderId");
    String orderedSub = OrderMapAttr.s(payload, "orderedSub");
    String idempotencyKey = OrderMapAttr.s(payload, "idempotencyKey");
    String targetId = targetId(payload);
    boolean invRollbackFailed = OrderMapAttr.bool(payload, "invRollbackFailed");
    boolean holdRollbackFailed = OrderMapAttr.bool(payload, "holdRollbackFailed");
    long appliedDelta = OrderMapAttr.lng(payload, "appliedDelta");
    long reservedQty = OrderMapAttr.lng(payload, "reservedQty");

    if (OrderMapAttr.isBlank(orderId) || OrderMapAttr.isBlank(targetId)) {
      throw new IllegalArgumentException(
          "prepare-compensate payload missing fields. id=" + outboxId);
    }

    if (holdRollbackFailed) {
      if (reservedQty <= 0) {
        throw new IllegalArgumentException("reservedQty missing for hold rollback. id=" + outboxId);
      }
    }

    if (invRollbackFailed) {
      if (appliedDelta == 0L) {
        throw new IllegalArgumentException("appliedDelta missing for inventory rollback. id=" + outboxId);
      }

      long compensateDelta = -appliedDelta;
    }
  }

  private void handleRefund(Map<String, Object> payload) {
    // 
  }

  private String targetId(Map<String, Object> payload) {
    String targetId = OrderMapAttr.s(payload, "targetId");
    if (!OrderMapAttr.isBlank(targetId)) {
      return targetId;
    }
    return OrderMapAttr.s(payload, "productId");
  }
}
