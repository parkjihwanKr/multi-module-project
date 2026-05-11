package com.memecommerce.order.infra.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.infra.outbox.OrderOutboxStatus;
import com.memecommerce.order.infra.outbox.OrderOutboxType;
import com.memecommerce.order.port.repository.OrderTxnRepositoryV2;
import com.memecommerce.order.port.service.OrderOutboxProcessorServiceV1;
import com.memecommerce.order.port.usecase.outbox.reqeust.ConsumeOrderOutboxRequest;
import com.memecommerce.order.port.usecase.outbox.command.OrderOutboxConsumeMessage;
import com.memecommerce.order.port.usecase.outbox.command.OrderOutboxStreamRecord;
import com.memecommerce.order.port.usecase.outbox.command.PublishOrderOutboxToQueueCommand;
import com.memecommerce.order.port.usecase.outbox.result.ConsumeOrderOutboxMessageResult;
import com.memecommerce.platform.adapters.core.map.ObjMapAttr;
import com.memecommerce.platform.adapters.core.sqs.SqsPublishTargets;
import com.memecommerce.platform.adapters.sqs.SqsEventPublisher;
import java.time.Clock;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import lombok.RequiredArgsConstructor;

// 외부 인프라의 조합이 이루어져있는 상황이기에, Transactional 위치는 Repository로 한정
@RequiredArgsConstructor
public class OrderOutboxProcessorServiceImplV1 implements OrderOutboxProcessorServiceV1 {

  private final Clock clock;
  private final String queueUrl;
  private final SqsEventPublisher publisher;
  private final ObjectMapper om;
  // outbox 상태 마킹용
  private final OrderTxnRepositoryV2 orderTxnRepository;

  // 타입이 String, Object라는 것을 명시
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

      if (ObjMapAttr.isBlank(id) || ObjMapAttr.isBlank(orderId)
          || ObjMapAttr.isBlank(type) || ObjMapAttr.isBlank(status))
        continue;

      // type 검증(모르는 타입이면 skip)
      try {
        OrderOutboxType.fromCode(type);
      } catch (Exception ignore) {
        continue;
      }

      // PENDING 아니면 예외 던지지 말고 skip (Streams 재시도 폭탄 방지)
      OrderOutboxStatus st;
      try {
        st = OrderOutboxStatus.from(status);
      } catch (Exception ignore) {
        continue;
      }
      if (st != OrderOutboxStatus.PENDING)
        continue;

      // payload: 변환 단계에서 이미 구성해온 것을 그대로 사용
      Map<String, Object> payload = r.payload();
      if (payload == null)
        payload = Map.of(
            "id", id, "orderId", orderId,
            "type", type, "status", status);

      // FIFO: type+orderId로 그룹 분리
      String groupId = SqsPublishTargets.group(type, orderId);
      String dedupId = SqsPublishTargets.dedup(id);

      // 1) SQS publish
      publisher.publish(queueUrl, payload, groupId, dedupId);

      // 2) publish 성공 후 outbox 상태 변경
      orderTxnRepository.markOutboxPublished(id, Instant.now(clock));
    }
  }

  @Override
  public void consume(ConsumeOrderOutboxRequest cmd) {
    if (cmd == null || cmd.messages() == null || cmd.messages().isEmpty())
      return;

    for (OrderOutboxConsumeMessage msg : cmd.messages()) {
      if (msg == null) continue;

      Map<String, Object> envelope = msg.envelope();
      if (envelope == null || envelope.isEmpty()) continue;

      String type = ObjMapAttr.asString(envelope.get("type"));
      String id = ObjMapAttr.asString(envelope.get("id"));
      String orderId = ObjMapAttr.asString(envelope.get("orderId"));

      if (ObjMapAttr.isBlank(type) || ObjMapAttr.isBlank(id) || ObjMapAttr.isBlank(orderId)) {
        if (!ObjMapAttr.isBlank(id)) {
          orderTxnRepository.markOutboxFailed(id, "Invalid envelope fields", Instant.now(clock));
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
          // payload가 Map으로 온 경우 merge(필요 정책에 따라 제거 가능)
          payload = new HashMap<>(envelope);
          for (Map.Entry<?, ?> e : payloadMap.entrySet()) {
            if (e.getKey() != null) payload.put(String.valueOf(e.getKey()), e.getValue());
          }
        }

        // 타입별 처리 (모르는 타입이면 예외)
        checkTypeAndProcessing(type, payload);

        // 여기 안 쓸 듯?
        // orderTxnRepository.markOutboxDone(id);

      } catch (Exception ex) {
        orderTxnRepository.markOutboxFailed(id,
            ex.getClass().getSimpleName() + ": " + ex.getMessage(), Instant.now(clock));
        throw new RuntimeException(ex);
      }
    }
  }

  @Override
  public boolean tryMarkProcessing(String outboxId) {
    return orderTxnRepository.tryMarkOutboxProcessing(outboxId, Instant.now(clock));
  }

  @Override
  public void markDone(String outboxId) {
    orderTxnRepository.markOutboxDone(outboxId, Instant.now(clock));
  }

  @Override
  public void markFailed(String outboxId, String reason) {
    orderTxnRepository.markOutboxFailed(outboxId, reason, Instant.now(clock));
  }

  @Override
  public ConsumeOrderOutboxMessageResult convertToMessageResult(
      OrderOutboxConsumeMessage message) {
    Map<String, Object> payload = normalizePayload(message.envelope());

    // 필수 필드
    String outboxId = ObjMapAttr.s(payload, "id");
    String orderId = ObjMapAttr.s(payload, "orderId");
    String productId = ObjMapAttr.s(payload, "productId");
    String type = ObjMapAttr.s(payload, "type");

    return ConsumeOrderOutboxMessageResult.builder()
        .outboxId(outboxId)
        .orderId(orderId)
        .productId(productId)
        .type(type)
        .idempotencyKey(ObjMapAttr.s(payload, "idempotencyKey"))
        .orderedSub(ObjMapAttr.s(payload, "orderedSub"))
        .reservedQty(ObjMapAttr.lng(payload, "reservedQty"))
        .inventoryAction(ObjMapAttr.s(payload, "inventoryAction"))
        .appliedDelta(ObjMapAttr.lng(payload, "appliedDelta"))
        .invRollbackFailed(ObjMapAttr.bool(payload, "invRollbackFailed"))
        .holdRollbackFailed(ObjMapAttr.bool(payload, "holdRollbackFailed"))
        .build();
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

  // 여기도 외부 포트와의 연결 단계를 infra에서 끊고 app 단계(orchestration layer 이전)
  // app이 알아볼 수 있는 Map 형태 또는, port 모듈의 객체로 수정해서 보여주기
  private void checkTypeAndProcessing(String type, Map<String, Object> payload) {
    switch (OrderOutboxType.fromCode(type)) {
      case TYPE_PREPARE_COMPENSATE -> handlePrepareCompensate(payload);
      case TYPE_REFUND_REQUESTED -> handleRefund(payload);
      case TYPE_STATUS_REQUESTED -> {
      }
      default -> throw new OrderCustomException(OrderExceptionCode.NOT_EXIST_OUTBOX_ORDER_TYPE);
    }
  }

  private void handlePrepareCompensate(Map<String, Object> payload) {
    // 필수 필드
    String outboxId = ObjMapAttr.s(payload, "id");
    String orderId = ObjMapAttr.s(payload, "orderId");
    String orderedSub = ObjMapAttr.s(payload, "orderedSub");
    String idempotencyKey = ObjMapAttr.s(payload, "idempotencyKey");
    String productId = ObjMapAttr.s(payload, "productId");

    // 원래 동기 롤백에서 실패했던 항목(= 재시도 대상)
    boolean invRollbackFailed = ObjMapAttr.bool(payload, "invRollbackFailed");
    boolean holdRollbackFailed = ObjMapAttr.bool(payload, "holdRollbackFailed");

    // 재고 보상에 필요한 값
    long appliedDelta = ObjMapAttr.lng(payload, "appliedDelta");
    // 예약 보상에 필요한 값
    long reservedQty = ObjMapAttr.lng(payload, "reservedQty");

    if (ObjMapAttr.isBlank(orderId) || ObjMapAttr.isBlank(productId)) {
      throw new IllegalArgumentException(
          "prepare-compensate payload missing fields. id=" + outboxId);
    }

    // 1) Reservation 보상(Release) 재시도
    if (holdRollbackFailed) {
      if (reservedQty <= 0) {
        throw new IllegalArgumentException("reservedQty missing for hold rollback. id=" + outboxId);
      }

//      inventoryReservationOutboundPort.release(
//          InventoryReservationHoldCommand.of(
//              orderId, orderId, productId, reservedQty,
//              Duration.ofMinutes(15L), orderedSub, idempotencyKey));
    }

    // 2) Inventory 보상(Delta 되돌리기) 재시도
    if (invRollbackFailed) {
      if (appliedDelta == 0L) {
        throw new IllegalArgumentException("appliedDelta missing for inventory rollback. id=" + outboxId);
      }

      long compensateDelta = -appliedDelta;

      // TODO(추천): applyReservedDelta에 outboxId를 넘겨 멱등 처리하는게 안전
      // inventoryOutboundPort.(productId, compensateDelta);
    }
  }

  private void handleRefund(Map<String, Object> payload) {
    // TODO: 환불 처리
  }
}
