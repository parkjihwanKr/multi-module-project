package com.memecommerce.order.infra.service;

import com.amazonaws.services.lambda.runtime.events.DynamodbEvent;
import com.amazonaws.services.lambda.runtime.events.SQSEvent;
import com.amazonaws.services.lambda.runtime.events.models.dynamodb.AttributeValue;
import com.fasterxml.jackson.core.type.TypeReference;
import com.memecommerce.platform.adapters.core.ddb.DdbAttr;
import com.memecommerce.platform.adapters.core.sqs.SqsEventPublisher;
import com.memecommerce.platform.adapters.core.sqs.SqsPublishTargets;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class OrderOutboxProcessorServiceV1 {

  private final String queueUrl;
  private final SqsEventPublisher publisher;

  // 현재 핸들러가 하던 필터 조건을 상수화
  private static final String OUTBOX_TYPE_REFUND_REQUESTED = "REFUND_REQUESTED";
  private static final String OUTBOX_STATUS_REQUESTED = "REQUESTED";

  private static final TypeReference<Map<String, Object>> MAP_REF = new TypeReference<>() {};

  public void publishToQueue(DynamodbEvent event) {
    if (event == null || event.getRecords() == null || event.getRecords().isEmpty()) return;

    for (DynamodbEvent.DynamodbStreamRecord r : event.getRecords()) {
      if (r == null || r.getEventName() == null) continue;

      // INSERT/MODIFY 만 처리 (기존 동일)
      String ev = r.getEventName();
      if (!"INSERT".equals(ev) && !"MODIFY".equals(ev)) continue;

      if (r.getDynamodb() == null || r.getDynamodb().getNewImage() == null) continue;
      Map<String, AttributeValue> img = r.getDynamodb().getNewImage();

      // 1) 필터링
      String type = DdbAttr.s(img, "type");
      String status = DdbAttr.s(img, "status");
      if (!OUTBOX_TYPE_REFUND_REQUESTED.equals(type)) continue;
      if (!OUTBOX_STATUS_REQUESTED.equals(status)) continue;

      // 2) 필수 키
      String eventId = DdbAttr.s(img, "eventId");
      String orderId = DdbAttr.s(img, "orderId");
      if (eventId == null || eventId.isBlank()) continue;
      if (orderId == null || orderId.isBlank()) continue;

      // 3) payload 조립 (기존 동일)
      Map<String, Object> payload = toJsonPayload(img);

      // 4) FIFO 규칙 (기존 동일)
      String groupId = SqsPublishTargets.group("REFUND", orderId);
      String dedupId = SqsPublishTargets.dedup(eventId);

      publisher.publish(queueUrl, payload, groupId, dedupId);
    }
  }

  public void consume(SQSEvent event) {
    if (event == null || event.getRecords() == null || event.getRecords().isEmpty())
      return;

    for (SQSEvent.SQSMessage msg : event.getRecords()) {
      if (msg == null)
        continue;

      Map<String, Object> payload = publisher.parseBody(msg.getBody(), MAP_REF);

      // 1) 타입 필터
      String type = asString(payload.get("type"));
      if (!OUTBOX_TYPE_REFUND_REQUESTED.equals(type))
        continue;

      // 2) 필수 값 검증
      String eventId = asString(payload.get("eventId"));
      String orderId = asString(payload.get("orderId"));
      String paymentKey = asString(payload.get("paymentKey"));

      if (isBlank(eventId) || isBlank(orderId) || isBlank(paymentKey)) {
        throw new IllegalStateException("Invalid payload: required fields missing"
            + " (eventId=" + eventId + ", orderId=" + orderId + ", paymentKey=" + paymentKey + ")");
      }

      // 3) 상태 체크(선택)
      String status = asString(payload.get("status"));
      if (!isBlank(status) && !OUTBOX_STATUS_REQUESTED.equals(status))
        continue;

      // 4) TODO: 실제 환불 처리 + outbox consumed 마킹(멱등)
      // refundProcessor.refund(RefundCommand.from(payload));
      // outboxRepository.markConsumed(eventId);
    }
  }

  private static Map<String, Object> toJsonPayload(Map<String, AttributeValue> img) {
    Map<String, Object> m = new HashMap<>();

    putIfNotNull(m, "eventId", DdbAttr.s(img, "eventId"));
    putIfNotNull(m, "type", DdbAttr.s(img, "type"));
    putIfNotNull(m, "status", DdbAttr.s(img, "status"));

    putIfNotNull(m, "orderId", DdbAttr.s(img, "orderId"));
    putIfNotNull(m, "orderedSub", DdbAttr.s(img, "orderedSub"));
    putIfNotNull(m, "idempotencyKey", DdbAttr.s(img, "idempotencyKey"));

    putIfNotNull(m, "paymentKey", DdbAttr.s(img, "paymentKey"));
    putIfNotNull(m, "paymentProvider", DdbAttr.s(img, "paymentProvider"));
    putIfNotNull(m, "paymentMethod", DdbAttr.s(img, "paymentMethod"));

    putIfNotNull(m, "refundMode", DdbAttr.s(img, "refundMode"));
    putIfNotNull(m, "refundRate", DdbAttr.nInt(img, "refundRate"));
    putIfNotNull(m, "reason", DdbAttr.s(img, "reason"));

    Long createdAt = DdbAttr.nLong(img, "createdAt");
    if (createdAt != null) {
      m.put("createdAt", createdAt);
      m.put("createdAtIso", Instant.ofEpochMilli(createdAt).toString());
    }

    return m;
  }

  private static void putIfNotNull(Map<String, Object> m, String k, Object v) {
    if (v == null) return;
    if (v instanceof String s && s.isBlank()) return;
    m.put(k, v);
  }

  private static String asString(Object v) {
    return v == null ? null : String.valueOf(v);
  }

  private static boolean isBlank(String s) {
    return s == null || s.isBlank();
  }
}
