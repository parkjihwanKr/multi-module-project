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
import com.memecommerce.platform.core.map.ObjMapAttr;
import com.memecommerce.platform.core.sqs.SqsPublishTargets;
import com.memecommerce.platform.aws.sqs.SqsEventPublisher;
import java.time.Clock;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import lombok.RequiredArgsConstructor;

// ?¸ë? ?¸í”„?¼ì˜ ì¡°í•©???´ë£¨?´ì ¸?ˆëŠ” ?í™©?´ê¸°?? Transactional ?„ì¹˜??Repositoryë¡??œì •
@RequiredArgsConstructor
public class OrderOutboxProcessorServiceImplV1 implements OrderOutboxProcessorServiceV1 {

  private final Clock clock;
  private final String queueUrl;
  private final SqsEventPublisher publisher;
  private final ObjectMapper om;
  // outbox ?íƒœ ë§ˆí‚¹??
  private final OrderTxnRepositoryV2 orderTxnRepository;

  // ?€?…ì´ String, Object?¼ëŠ” ê²ƒì„ ëª…ì‹œ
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

      // type ê²€ì¦?ëª¨ë¥´???€?…ì´ë©?skip)
      try {
        OrderOutboxType.fromCode(type);
      } catch (Exception ignore) {
        continue;
      }

      // PENDING ?„ë‹ˆë©??ˆì™¸ ?˜ì?ì§€ ë§ê³  skip (Streams ?¬ì‹œ????ƒ„ ë°©ì?)
      OrderOutboxStatus st;
      try {
        st = OrderOutboxStatus.from(status);
      } catch (Exception ignore) {
        continue;
      }
      if (st != OrderOutboxStatus.PENDING)
        continue;

      // payload: ë³€???¨ê³„?ì„œ ?´ë? êµ¬ì„±?´ì˜¨ ê²ƒì„ ê·¸ë?ë¡??¬ìš©
      Map<String, Object> payload = r.payload();
      if (payload == null)
        payload = Map.of(
            "id", id, "orderId", orderId,
            "type", type, "status", status);

      // FIFO: type+orderIdë¡?ê·¸ë£¹ ë¶„ë¦¬
      String groupId = SqsPublishTargets.group(type, orderId);
      String dedupId = SqsPublishTargets.dedup(id);

      // 1) SQS publish
      publisher.publish(queueUrl, payload, groupId, dedupId);

      // 2) publish ?±ê³µ ??outbox ?íƒœ ë³€ê²?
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
          // payloadê°€ Map?¼ë¡œ ??ê²½ìš° merge(?„ìš” ?•ì±…???°ë¼ ?œê±° ê°€??
          payload = new HashMap<>(envelope);
          for (Map.Entry<?, ?> e : payloadMap.entrySet()) {
            if (e.getKey() != null) payload.put(String.valueOf(e.getKey()), e.getValue());
          }
        }

        // ?€?…ë³„ ì²˜ë¦¬ (ëª¨ë¥´???€?…ì´ë©??ˆì™¸)
        checkTypeAndProcessing(type, payload);

        // ?¬ê¸° ??????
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

    // ?„ìˆ˜ ?„ë“œ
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

  // ?¬ê¸°???¸ë? ?¬íŠ¸?€???°ê²° ?¨ê³„ë¥?infra?ì„œ ?Šê³  app ?¨ê³„(orchestration layer ?´ì „)
  // app???Œì•„ë³????ˆëŠ” Map ?•íƒœ ?ëŠ”, port ëª¨ë“ˆ??ê°ì²´ë¡??˜ì •?´ì„œ ë³´ì—¬ì£¼ê¸°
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
    // ?„ìˆ˜ ?„ë“œ
    String outboxId = ObjMapAttr.s(payload, "id");
    String orderId = ObjMapAttr.s(payload, "orderId");
    String orderedSub = ObjMapAttr.s(payload, "orderedSub");
    String idempotencyKey = ObjMapAttr.s(payload, "idempotencyKey");
    String productId = ObjMapAttr.s(payload, "productId");

    // ?ë˜ ?™ê¸° ë¡¤ë°±?ì„œ ?¤íŒ¨?ˆë˜ ??ª©(= ?¬ì‹œ???€??
    boolean invRollbackFailed = ObjMapAttr.bool(payload, "invRollbackFailed");
    boolean holdRollbackFailed = ObjMapAttr.bool(payload, "holdRollbackFailed");

    // ?¬ê³  ë³´ìƒ???„ìš”??ê°?
    long appliedDelta = ObjMapAttr.lng(payload, "appliedDelta");
    // ?ˆì•½ ë³´ìƒ???„ìš”??ê°?
    long reservedQty = ObjMapAttr.lng(payload, "reservedQty");

    if (ObjMapAttr.isBlank(orderId) || ObjMapAttr.isBlank(productId)) {
      throw new IllegalArgumentException(
          "prepare-compensate payload missing fields. id=" + outboxId);
    }

    // 1) Reservation ë³´ìƒ(Release) ?¬ì‹œ??
    if (holdRollbackFailed) {
      if (reservedQty <= 0) {
        throw new IllegalArgumentException("reservedQty missing for hold rollback. id=" + outboxId);
      }

//      inventoryReservationOutboundPort.release(
//          InventoryReservationHoldCommand.of(
//              orderId, orderId, productId, reservedQty,
//              Duration.ofMinutes(15L), orderedSub, idempotencyKey));
    }

    // 2) Inventory ë³´ìƒ(Delta ?˜ëŒë¦¬ê¸°) ?¬ì‹œ??
    if (invRollbackFailed) {
      if (appliedDelta == 0L) {
        throw new IllegalArgumentException("appliedDelta missing for inventory rollback. id=" + outboxId);
      }

      long compensateDelta = -appliedDelta;

      // TODO(ì¶”ì²œ): applyReservedDelta??outboxIdë¥??˜ê²¨ ë©±ë“± ì²˜ë¦¬?˜ëŠ”ê²??ˆì „
      // inventoryOutboundPort.(productId, compensateDelta);
    }
  }

  private void handleRefund(Map<String, Object> payload) {
    // TODO: ?˜ë¶ˆ ì²˜ë¦¬
  }
}
