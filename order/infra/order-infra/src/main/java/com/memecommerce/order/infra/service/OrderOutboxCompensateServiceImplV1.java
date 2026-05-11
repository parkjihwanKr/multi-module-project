package com.memecommerce.order.infra.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.order.infra.outbox.OrderOutboxType;
import com.memecommerce.order.port.repository.OrderTxnRepositoryV2;
import com.memecommerce.order.port.service.OrderOutboxCompensateServiceV1;
import com.memecommerce.order.port.usecase.event.OrderOutboxConfirmPaymentFailureRequest;
import com.memecommerce.order.port.usecase.event.OrderOutboxPrepareCompensateRequest;
import com.memecommerce.order.port.usecase.txn.command.PrepareOutboxCommand;
import java.time.Clock;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class OrderOutboxCompensateServiceImplV1 implements OrderOutboxCompensateServiceV1 {
  private final Clock clock;
  private final ObjectMapper om;
  private final OrderTxnRepositoryV2 orderTxnRepository;

  @Override
  public void request(OrderOutboxPrepareCompensateRequest req) {
    try {
      String id = generateId(req.getOrderId());

      // payload는 선택(확장용). 핵심 필드는 테이블 컬럼에도 반드시 있어야 publish/consume이 안정적.
      Map<String, Object> payload = new LinkedHashMap<>();
      payload.put("id", id);
      payload.put("type", OrderOutboxType.TYPE_PREPARE_COMPENSATE.getCode());
      payload.put("status", "PENDING");
      payload.put("orderId", req.getOrderId());
      payload.put("idempotencyKey", req.getIdempotencyKey());
      payload.put("productId", req.getProductId());
      payload.put("reservedQty", req.getReservedQty());
      payload.put("prepareMode", req.getPrepareMode().name());
      payload.put("inventoryAction", req.getInventoryAction());
      payload.put("inventoryApplied", req.isInventoryApplied());
      payload.put("appliedDelta", req.getAppliedDelta());
      payload.put("invRollbackFailed", req.isInvRollbackFailed());
      payload.put("holdDone", req.isHoldDone());
      payload.put("holdRollbackFailed", req.isHoldRollbackFailed());
      payload.put("createdAt", Instant.now().toEpochMilli());

      String payloadJson = om.writeValueAsString(payload);

      orderTxnRepository.putPrepareOutboxRequested(
          PrepareOutboxCommand.of(
              id, req.getIdempotencyKey(),
              OrderOutboxType.TYPE_PREPARE_COMPENSATE.getCode(), payloadJson),
          Instant.now(clock));
    } catch (Exception ignore) {
      // outbox put 실패는 마지막 안전장치 실패 -> 로그/알람으로 추적
    }
  }

  private String generateId(String orderId){
    return OrderOutboxType.TYPE_PREPARE_COMPENSATE + "#" + orderId;
  }

  @Override
  public void requestConfirmPaymentFailure(OrderOutboxConfirmPaymentFailureRequest req) {
    try {
      String id = OrderOutboxType.TYPE_CONFIRM_PAYMENT_FAILED + "#" + req.getOrderId();

      Map<String, Object> payload = new LinkedHashMap<>();
      payload.put("id", id);
      payload.put("type", OrderOutboxType.TYPE_CONFIRM_PAYMENT_FAILED.getCode());
      payload.put("status", "PENDING");
      payload.put("orderId", req.getOrderId());
      payload.put("idempotencyKey", req.getIdempotencyKey());
      payload.put("productId", req.getProductId());
      payload.put("orderedSub", req.getOrderedSub());
      payload.put("failureReason", req.getFailureReason());
      payload.put("createdAt", Instant.now().toEpochMilli());

      String payloadJson = om.writeValueAsString(payload);

      orderTxnRepository.putPrepareOutboxRequested(
          PrepareOutboxCommand.of(
              id,
              req.getIdempotencyKey(),
              OrderOutboxType.TYPE_CONFIRM_PAYMENT_FAILED.getCode(),
              payloadJson),
          Instant.now(clock));
    } catch (Exception ignore) {
      // Last-resort compensation recording must not hide the original confirm-payment failure.
    }
  }
}
