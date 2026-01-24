package com.memecommerce.order.app.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.inventory.port.export.InventoryCommandOutboundPortV1;
import com.memecommerce.order.port.repository.OrderTxnRepositoryV1;
import com.memecommerce.order.port.service.OrderOutboxProcessorApplicationServiceV1;
import com.memecommerce.order.port.usecase.txn.command.OrderDraftPrepareCommand;
import com.memecommerce.order.port.usecase.txn.command.PrepareOutboxCommand;
import com.memecommerce.order.port.usecase.txn.command.PrepareTxnCommand.PrepareMode;
import com.memecommerce.reservation.port.export.InventoryReservationOutboundPortV1;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class OrderOutboxProcessorApplicationServiceImplV1
    implements OrderOutboxProcessorApplicationServiceV1 {

  public static final String TYPE_PREPARE_COMPENSATE = "PREPARE_COMPENSATE";

  private final ObjectMapper om;

  // outbox table에 put/mark 하는 포트(현재는 repo에 메서드가 있으니 그대로 사용)
  private final OrderTxnRepositoryV1 orderTxnRepository;

  // 보상 실행용 포트들
  private final InventoryCommandOutboundPortV1 inventoryOutboundPort;
  private final InventoryReservationOutboundPortV1 reservationOutboundPort;

  @Override
  public void requestPrepareCompensate(
      OrderDraftPrepareCommand orderDraftPrepareCommand,
      Long reservedQty,
      PrepareMode prepareMode,
      String productId,
      long appliedDelta,
      boolean holdDone,
      boolean inventoryApplied,
      boolean invRollbackFailed,
      boolean holdRollbackFailed
  ) {
    try {
      String orderId = orderDraftPrepareCommand.getCurrentOrderId();
      String outboxId = TYPE_PREPARE_COMPENSATE + "#" + orderId;

      Map<String, Object> payload = new LinkedHashMap<>();
      payload.put("outboxId", outboxId);
      payload.put("type", TYPE_PREPARE_COMPENSATE);
      payload.put("orderId", orderId);
      payload.put("productId", productId);

      payload.put("inventoryApplied", inventoryApplied);
      payload.put("appliedDelta", appliedDelta);
      payload.put("invRollbackFailed", invRollbackFailed);

      payload.put("holdDone", holdDone);
      payload.put("holdRollbackFailed", holdRollbackFailed);

      // release를 위해 최소 정보가 필요함
      // (가능하면 reservationCommand 전체가 아니라 필드 DTO로 넣는 걸 추천)
      payload.put("reservedQty", reservedQty);

      payload.put("prepareMode", prepareMode.name());
      payload.put("createdAt", Instant.now().toEpochMilli());

      String payloadJson = om.writeValueAsString(payload);

      orderTxnRepository.putPrepareOutboxRequested(
          PrepareOutboxCommand.of(outboxId, TYPE_PREPARE_COMPENSATE, payloadJson)
      );
    } catch (Exception ignore) {
      // outbox put 실패는 최종적으로 운영에서 로그/알람으로 추적
    }
  }

  @Override
  public void consumePayload(Map<String, Object> payload) {
    String type = asString(payload.get("type"));
    if (!TYPE_PREPARE_COMPENSATE.equals(type)) {
      // 여기서는 prepare 보상만 처리(다른 타입은 확장)
      return;
    }

    String outboxId = asString(payload.get("outboxId"));
    String productId = asString(payload.get("productId"));

    boolean invRollbackFailed = asBool(payload.get("invRollbackFailed"));
    boolean holdRollbackFailed = asBool(payload.get("holdRollbackFailed"));
    long appliedDelta = asLong(payload.get("appliedDelta"));

    // 1) inventory 보상 재시도(실패했었던 경우만)
    if (invRollbackFailed && appliedDelta != 0L) {
      inventoryOutboundPort.applyReservedDelta(productId, -appliedDelta);
    }

    // 2) reservation 보상 재시도(실패했었던 경우만)
    if (holdRollbackFailed) {
      Object rcObj = payload.get("reservationCommand");
      if (rcObj != null) {
        // reservationCommand를 DTO로 고정 후 convertValue로 복원
        // InventoryReservationHoldCommand rc = om.convertValue(rcObj, InventoryReservationHoldCommand.class);
        // reservationOutboundPort.release(rc);
      }
      // (더 안정적으로 하려면 releaseByOrderId 같은 포트를 두는 게 베스트)
    }

    // 3) 성공하면 outbox DONE
    orderTxnRepository.markOutboxDone(outboxId);
  }

  private static String asString(Object v) { return v == null ? null : String.valueOf(v); }
  private static boolean asBool(Object v) {
    if (v == null) return false;
    if (v instanceof Boolean b) return b;
    return Boolean.parseBoolean(String.valueOf(v));
  }
  private static long asLong(Object v) {
    if (v == null) return 0L;
    if (v instanceof Number n) return n.longValue();
    try { return Long.parseLong(String.valueOf(v)); } catch (Exception e) { return 0L; }
  }
}
