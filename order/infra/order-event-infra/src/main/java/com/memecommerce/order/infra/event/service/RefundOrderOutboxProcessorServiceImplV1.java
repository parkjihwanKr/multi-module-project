package com.memecommerce.order.infra.event.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.order.infra.ddb.outbox.OrderOutboxStatus;
import com.memecommerce.order.infra.ddb.outbox.OrderOutboxType;
import com.memecommerce.order.infra.event.mapper.OrderMapAttr;
import com.memecommerce.order.infra.event.repository.OrderEventDdbAdapterV1;
import com.memecommerce.order.port.event.service.RefundOrderOutboxProcessorServiceV1;
import com.memecommerce.order.port.event.usecase.command.PublishOrderOutboxToQueueCommand;
import com.memecommerce.order.port.event.usecase.message.OrderOutboxConsumeMessage;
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
public class RefundOrderOutboxProcessorServiceImplV1
    implements RefundOrderOutboxProcessorServiceV1 {

  private final Clock clock;
  private final String refundQueueUrl;
  private final SqsEventPublisher publisher;
  private final ObjectMapper om;
  private final OrderEventDdbAdapterV1 adapter;

  private static final TypeReference<Map<String, Object>> MAP_REF2 = new TypeReference<>() {};

  @Override
  public void publishToQueue(PublishOrderOutboxToQueueCommand cmd) {
    if (cmd == null || cmd.records() == null || cmd.records().isEmpty()) return;

    for (OrderOutboxStreamRecord r : cmd.records()) {
      if (r == null) continue;

      String id = r.id();
      String orderId = r.orderId();
      String type = r.type();
      String status = r.status();

      if (OrderMapAttr.isBlank(id) || OrderMapAttr.isBlank(orderId)
          || OrderMapAttr.isBlank(type) || OrderMapAttr.isBlank(status)) {
        continue;
      }

      OrderOutboxType ot;
      try {
        ot = OrderOutboxType.fromCode(type);
      } catch (Exception ignore) {
        continue;
      }
      if (ot != OrderOutboxType.TYPE_REFUND_REQUESTED) continue;

      OrderOutboxStatus st;
      try {
        st = OrderOutboxStatus.from(status);
      } catch (Exception ignore) {
        continue;
      }
      if (st != OrderOutboxStatus.PENDING) continue;

      Map<String, Object> payload = r.payload();
      if (payload == null) {
        payload = Map.of("id", id, "orderId", orderId, "type", type, "status", status);
      }

      String groupId = SqsPublishTargets.group(OrderOutboxType.TYPE_REFUND_REQUESTED.getCode(), orderId);
      String dedupId = SqsPublishTargets.dedup(id);

      publisher.publish(refundQueueUrl, payload, groupId, dedupId);

      // 
      adapter.markOutboxPublished(id, Instant.now(clock));
    }
  }

  @Override
  public ConsumeOrderOutboxMessageResult convertToMessageResult(OrderOutboxConsumeMessage msg) {
    if (msg == null) throw new IllegalArgumentException("message is null");

    Map<String, Object> envelope = msg.envelope();
    if (envelope == null || envelope.isEmpty())
      throw new IllegalArgumentException("envelope is empty");

    String type = OrderMapAttr.asString(envelope.get("type"));
    String outboxId = OrderMapAttr.asString(envelope.get("id"));
    String orderId = OrderMapAttr.asString(envelope.get("orderId"));
    String targetId = targetId(envelope);

    if (OrderMapAttr.isBlank(type) || OrderMapAttr.isBlank(outboxId) || OrderMapAttr.isBlank(orderId)) {
      throw new IllegalArgumentException("Invalid envelope fields");
    }

    // 
    OrderOutboxType ot = OrderOutboxType.fromCode(type);
    if (ot != OrderOutboxType.TYPE_REFUND_REQUESTED) {
      throw new IllegalArgumentException("Not a refund outbox message: " + type);
    }

    // 
    Map<String, Object> merged = envelope;

    Object rawPayload = envelope.get("payload");
    try {
      if (rawPayload instanceof String payloadJson && !payloadJson.isBlank()) {
        Map<String, Object> inner = om.readValue(payloadJson, MAP_REF2);
        merged = new HashMap<>(envelope);
        if (inner != null) merged.putAll(inner);
      } else if (rawPayload instanceof Map<?, ?> payloadMap) {
        merged = new HashMap<>(envelope);
        for (Map.Entry<?, ?> e : payloadMap.entrySet()) {
          if (e.getKey() != null) merged.put(String.valueOf(e.getKey()), e.getValue());
        }
      }
    } catch (Exception e) {
      throw new RuntimeException("Failed to parse payload JSON", e);
    }

    // 
    if (OrderMapAttr.isBlank(targetId)) {
      targetId = targetId(merged);
    }

    // 
    ConsumeOrderOutboxMessageResult result =
        ConsumeOrderOutboxMessageResult.of(outboxId, orderId, targetId, type);
    return result;
  }

  private static String targetId(Map<String, Object> payload) {
    String targetId = OrderMapAttr.asString(payload.get("targetId"));
    if (!OrderMapAttr.isBlank(targetId)) {
      return targetId;
    }
    return OrderMapAttr.asString(payload.get("productId"));
  }

  @Override
  public boolean tryMarkProcessing(String outboxId) {
    return adapter.tryMarkOutboxProcessing(outboxId, Instant.now(clock));
  }

  @Override
  public void markDone(String orderId, String refundIdemKey, String outboxId) {
    Instant now = Instant.now(clock);
    adapter.markOutboxDone(outboxId, now);
  }

  @Override
  public void markFailed(String outboxId, String reason) {
    adapter.markOutboxFailed(outboxId, reason, Instant.now(clock));
  }
}
