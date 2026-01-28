package com.memecommerce.order.infra.service;

import com.amazonaws.services.lambda.runtime.events.DynamodbEvent;
import com.amazonaws.services.lambda.runtime.events.SQSEvent;
import com.amazonaws.services.lambda.runtime.events.models.dynamodb.AttributeValue;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.inventory.port.export.InventoryCommandOutboundPortV1;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.infra.outbox.OrderOutboxStatus;
import com.memecommerce.order.infra.outbox.OrderOutboxType;
import com.memecommerce.order.port.repository.OrderTxnRepositoryV2;
import com.memecommerce.order.port.service.OrderOutboxProcessorServiceV1;
import com.memecommerce.order.port.usecase.outbox.command.OrderOutboxStreamRecord;
import com.memecommerce.order.port.usecase.outbox.command.PublishOrderOutboxToQueueCommand;
import com.memecommerce.platform.adapters.core.ddb.DdbAttr;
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

  private static final TypeReference<Map<String, Object>> MAP_REF = new TypeReference<>() {};
  private static final TypeReference<Map<String, Object>> MAP_REF2 = new TypeReference<>() {};

  public void publishToQueue(DynamodbEvent event) {
    if (event == null || event.getRecords() == null || event.getRecords().isEmpty())
      return;

    for (DynamodbEvent.DynamodbStreamRecord r : event.getRecords()) {
      if (r == null || r.getEventName() == null) continue;

      // 권장: INSERT만 처리(가장 안전). MODIFY까지 열면 status 업데이트에 의해 중복 publish 가능.
      String ev = r.getEventName();
      if (!"INSERT".equals(ev)) continue;

      if (r.getDynamodb() == null || r.getDynamodb().getNewImage() == null) continue;
      Map<String, AttributeValue> img = r.getDynamodb().getNewImage();

      String id = DdbAttr.s(img, "id");
      String orderId = DdbAttr.s(img, "orderId");
      String type = DdbAttr.s(img, "type");
      String status = DdbAttr.s(img, "status");

      if (isBlank(id) || isBlank(orderId) || isBlank(type) || isBlank(status)) continue;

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
      if (st != OrderOutboxStatus.PENDING) continue;

      // payload 조립: 핵심 필드 + payload 문자열 포함
      Map<String, Object> payload = toJsonPayload(img);

      // FIFO: type+orderId로 그룹 분리
      String groupId = SqsPublishTargets.group(type, orderId);
      String dedupId = SqsPublishTargets.dedup(id);

      // 1) SQS publish
      publisher.publish(queueUrl, payload, groupId, dedupId);

      // 2) publish 성공 후 outbox 상태 변경(선택이지만 강력 추천)
      //    - 레이스/중복 publish 방지 + 운영 가시성
      orderTxnRepository.markOutboxProcessing(id);
    }
  }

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

      if (isBlank(id) || isBlank(orderId) || isBlank(type) || isBlank(status))
        continue;

      // type 검증(모르는 타입이면 skip)
      try {
        OrderOutboxType.fromCode(type);
      } catch (Exception ignore) {
        continue;
      }

      // PENDING 아니면 예외 던지지 말고 skip (재시도 폭탄 방지)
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

  public void consume(SQSEvent event) {
    if (event == null || event.getRecords() == null || event.getRecords().isEmpty())
      return;

    for (SQSEvent.SQSMessage msg : event.getRecords()) {
      if (msg == null || isBlank(msg.getBody())) continue;

      Map<String, Object> envelope = publisher.parseBody(msg.getBody(), MAP_REF);

      String type = asString(envelope.get("type"));
      String id = asString(envelope.get("id"));
      String orderId = asString(envelope.get("orderId"));

      if (isBlank(type) || isBlank(id) || isBlank(orderId)) {
        // SQS는 invalid 메시지를 계속 재시도할 수 있으니,
        // 여기서는 throw 대신 FAILED로 마킹하고 return/continue 하는게 운영에 유리.
        orderTxnRepository.markOutboxFailed(id, "Invalid envelope fields");
        continue;
      }

      try {
        // 공통: payload 문자열 있으면 파싱해서 merge(prepare-compensate에 필요)
        Map<String, Object> payload = envelope;
        String payloadJson = asString(envelope.get("payload"));
        if (!isBlank(payloadJson)) {
          Map<String, Object> inner = om.readValue(payloadJson, MAP_REF2);
          // inner가 우선(필요시)
          payload = new HashMap<>(envelope);
          payload.putAll(inner);
        }

        // 타입별 처리
        checkTypeAndProcessing(type, payload);

        // 모르는 타입이면 skip(또는 failed)
        orderTxnRepository.markOutboxFailed(id, "Unknown outbox type: " + type);

      } catch (Exception ex) {
        // 실패 기록 후 throw 하면 SQS 재시도/ DLQ로 보낼 수 있음
        orderTxnRepository.markOutboxFailed(id, ex.getClass().getSimpleName() + ": " + ex.getMessage());
        throw new RuntimeException(ex);
      }
    }
  }

  private void checkTypeAndProcessing(String type, Map<String, Object> payload){
    switch (OrderOutboxType.fromCode(type)){
      case TYPE_PREPARE_COMPENSATE -> handlePrepareCompensate(payload);
      case TYPE_REFUND_REQUESTED -> handleRefund(payload);
      default -> throw new OrderCustomException(
          OrderExceptionCode.NOT_EXIST_OUTBOX_ORDER_TYPE);
    }
  }

  private void handlePrepareCompensate(Map<String, Object> payload) {
    // 필수 필드
    String outboxId = s(payload, "id");         // outbox pk
    String orderId = s(payload, "orderId");
    String orderedSub = s(payload, "orderedSub");
    String idempotencyKey = s(payload, "idempotencyKey");
    String productId = s(payload, "productId");

    // 원래 동기 롤백에서 실패했던 항목(= 재시도 대상)
    boolean invRollbackFailed = bool(payload, "invRollbackFailed");
    boolean holdRollbackFailed = bool(payload, "holdRollbackFailed");

    // 재고 보상에 필요한 값
    long appliedDelta = lng(payload, "appliedDelta"); // prepare에서 inventory에 적용했던 delta
    // 예약 보상에 필요한 값
    long reservedQty = lng(payload, "reservedQty");
    String prepareMode = s(payload, "prepareMode");   // 예: "NEW", "OVERWRITE" 등(너 enum name 넣는 값)

    if (isBlank(orderId) || isBlank(productId)) {
      // payload 자체가 불량이면 재시도해도 의미 없으니 예외로 올려서 DLQ/FAILED 처리 유도
      throw new IllegalArgumentException("prepare-compensate payload missing fields. id=" + outboxId);
    }

    // ---- 1) Reservation 보상(Release) 재시도 ----
    //  - retry 시 중복 release 위험이 있으니, 이 호출은 "orderId 기준 멱등"이 되도록 포트/infra에서 보장하는게 베스트
    if (holdRollbackFailed) {
      if (reservedQty <= 0) {
        // release를 해야 한다는데 qty가 없으면 복구 불가. 실패로 보내는게 안전.
        throw new IllegalArgumentException("reservedQty missing for hold rollback. id=" + outboxId);
      }

      // 포트에 이런 형태의 API를 둬서 "outbox payload로 재구성 가능한" release가 가능하게
      // 예) releaseByOrderId(orderId, productId, qty, prepareMode, idemKey/outboxId)
      inventoryReservationOutboundPort.release(
          InventoryReservationHoldCommand.of(
              orderId, orderId, productId, reservedQty,
              Duration.ofMinutes(15L), orderedSub, idempotencyKey));
    }

    // 2) Inventory 보상(Delta 되돌리기) 재시도
    //  - 가장 위험한 케이스: (reservation release 성공) + (inventory rollback 실패) 후 메시지 재시도
    //    -> inventory rollback이 중복 적용되면 수량이 깨짐.
    //  - 따라서 inventoryOutboundPort에도 outboxId 같은 멱등 키를 전달하거나,
    //    내부적으로 "eventId 기반 1회 적용"을 강제하는 방식이 필요.
    if (invRollbackFailed) {
      if (appliedDelta == 0L) {
        // invRollbackFailed인데 delta가 0이면 정보 부족/불일치. 일단 스킵보다는 실패로 보내는게 안전.
        throw new IllegalArgumentException("appliedDelta missing for inventory rollback. id=" + outboxId);
      }

      // prepare에서 +delta를 적용했다면, 보상은 -delta
      long compensateDelta = -appliedDelta;

      // applyReservedDelta에 outboxId를 넘겨서 멱등 처리
      inventoryOutboundPort.applyReservedDelta(
          productId, compensateDelta);
    }
  }

  private void handleRefund(Map<String, Object> payload) {
    // TODO: 환불 처리
  }

  private static Map<String, Object> toJsonPayload(Map<String, AttributeValue> img) {
    Map<String, Object> m = new HashMap<>();
    putIfNotNull(m, "id", DdbAttr.s(img, "id"));
    putIfNotNull(m, "type", DdbAttr.s(img, "type"));
    putIfNotNull(m, "status", DdbAttr.s(img, "status"));

    putIfNotNull(m, "orderId", DdbAttr.s(img, "orderId"));
    putIfNotNull(m, "idempotencyKey", DdbAttr.s(img, "idempotencyKey"));

    // 핵심: payload 문자열을 포함 (prepare-compensate에서 사용)
    putIfNotNull(m, "payload", DdbAttr.s(img, "payload"));
    putIfNotNull(m, "createdAt", DdbAttr.nLong(img, "createdAt"));
    return m;
  }

  private static void putIfNotNull(Map<String, Object> m, String k, Object v) {
    if (v == null) return;
    if (v instanceof String s && s.isBlank()) return;
    m.put(k, v);
  }

  private static String asString(Object v) { return v == null ? null : String.valueOf(v); }
  private static boolean isBlank(String s) { return s == null || s.isBlank(); }
  private static String s(Map<String, Object> m, String k) {
    Object v = m.get(k);
    return v == null ? null : String.valueOf(v);
  }

  private static long lng(Map<String, Object> m, String k) {
    Object v = m.get(k);
    if (v == null) return 0L;
    if (v instanceof Number n) return n.longValue();
    try { return Long.parseLong(String.valueOf(v)); }
    catch (Exception e) { return 0L; }
  }

  private static boolean bool(Map<String, Object> m, String k) {
    Object v = m.get(k);
    if (v instanceof Boolean b) return b;
    if (v == null) return false;
    return Boolean.parseBoolean(String.valueOf(v));
  }
}
