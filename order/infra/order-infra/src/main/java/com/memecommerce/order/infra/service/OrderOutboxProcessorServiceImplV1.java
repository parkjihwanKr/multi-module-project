package com.memecommerce.order.infra.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.inventory.port.export.InventoryCommandOutboundPortV1;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.infra.outbox.OrderOutboxStatus;
import com.memecommerce.order.infra.outbox.OrderOutboxType;
import com.memecommerce.order.port.repository.OrderTxnRepositoryV2;
import com.memecommerce.order.port.service.OrderOutboxProcessorServiceV1;
import com.memecommerce.order.port.usecase.outbox.command.ConsumeOrderOutboxCommand;
import com.memecommerce.order.port.usecase.outbox.command.OrderOutboxConsumeMessage;
import com.memecommerce.order.port.usecase.outbox.command.OrderOutboxStreamRecord;
import com.memecommerce.order.port.usecase.outbox.command.PublishOrderOutboxToQueueCommand;
import com.memecommerce.platform.adapters.core.map.ObjMapAttr;
import com.memecommerce.platform.adapters.core.sqs.SqsEventPublisher;
import com.memecommerce.platform.adapters.core.sqs.SqsPublishTargets;
import com.memecommerce.reservation.port.export.InventoryReservationOutboundPortV1;
import com.memecommerce.reservation.port.usecase.command.InventoryReservationHoldCommand;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class OrderOutboxProcessorServiceImplV1 implements OrderOutboxProcessorServiceV1 {

  private final String queueUrl;
  private final SqsEventPublisher publisher;
  private final ObjectMapper om;

  // 외부 포트
  private final InventoryCommandOutboundPortV1 inventoryOutboundPort;
  private final InventoryReservationOutboundPortV1 inventoryReservationOutboundPort;

  // outbox 상태 마킹용
  private final OrderTxnRepositoryV2 orderTxnRepository;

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
        payload = Map.of("id", id, "orderId", orderId, "type", type, "status", status);

      // FIFO: type+orderId로 그룹 분리
      String groupId = SqsPublishTargets.group(type, orderId);
      String dedupId = SqsPublishTargets.dedup(id);

      // 1) SQS publish
      publisher.publish(queueUrl, payload, groupId, dedupId);

      // 2) publish 성공 후 outbox 상태 변경
      orderTxnRepository.markOutboxProcessing(id);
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

      String type = ObjMapAttr.asString(envelope.get("type"));
      String id = ObjMapAttr.asString(envelope.get("id"));
      String orderId = ObjMapAttr.asString(envelope.get("orderId"));

      if (ObjMapAttr.isBlank(type) || ObjMapAttr.isBlank(id) || ObjMapAttr.isBlank(orderId)) {
        if (!ObjMapAttr.isBlank(id)) {
          orderTxnRepository.markOutboxFailed(id, "Invalid envelope fields");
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
        orderTxnRepository.markOutboxDone(id);

      } catch (Exception ex) {
        orderTxnRepository.markOutboxFailed(id,
            ex.getClass().getSimpleName() + ": " + ex.getMessage());
        throw new RuntimeException(ex);
      }
    }
  }

  private void checkTypeAndProcessing(String type, Map<String, Object> payload) {
    switch (OrderOutboxType.fromCode(type)) {
      case TYPE_PREPARE_COMPENSATE -> handlePrepareCompensate(payload);
      case TYPE_REFUND_REQUESTED -> handleRefund(payload);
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

      inventoryReservationOutboundPort.release(
          InventoryReservationHoldCommand.of(
              orderId, orderId, productId, reservedQty,
              Duration.ofMinutes(15L), orderedSub, idempotencyKey));
    }

    // 2) Inventory 보상(Delta 되돌리기) 재시도
    if (invRollbackFailed) {
      if (appliedDelta == 0L) {
        throw new IllegalArgumentException("appliedDelta missing for inventory rollback. id=" + outboxId);
      }

      long compensateDelta = -appliedDelta;

      // TODO(추천): applyReservedDelta에 outboxId를 넘겨 멱등 처리하는게 안전
      inventoryOutboundPort.applyReservedDelta(productId, compensateDelta);
    }
  }

  private void handleRefund(Map<String, Object> payload) {
    // TODO: 환불 처리
  }
}
