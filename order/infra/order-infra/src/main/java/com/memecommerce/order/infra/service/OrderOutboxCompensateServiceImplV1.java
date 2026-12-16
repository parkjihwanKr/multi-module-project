package com.memecommerce.order.infra.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.infra.ddb.outbox.OrderOutboxType;
import com.memecommerce.order.infra.repository.OrderTxnDdbAdapterV1;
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
  private final OrderTxnDdbAdapterV1 adapter;

  @Override
  public void request(OrderOutboxPrepareCompensateRequest req) {
    String id = generatePrepareCompensateId(req.getOrderId());

    Map<String, Object> payload = new LinkedHashMap<>();
    payload.put("id", id);
    payload.put("type", OrderOutboxType.TYPE_PREPARE_COMPENSATE.getCode());
    payload.put("status", "PENDING");
    payload.put("orderId", req.getOrderId());
    payload.put("idempotencyKey", req.getIdempotencyKey());
    payload.put("targetId", req.getTargetId());
    payload.put("reservedQty", req.getReservedQty());
    payload.put("prepareMode", req.getPrepareMode().name());
    payload.put("inventoryAction", req.getInventoryAction());
    payload.put("inventoryApplied", req.isInventoryApplied());
    payload.put("appliedDelta", req.getAppliedDelta());
    payload.put("invRollbackFailed", req.isInvRollbackFailed());
    payload.put("holdDone", req.isHoldDone());
    payload.put("holdRollbackFailed", req.isHoldRollbackFailed());
    payload.put("createdAt", Instant.now(clock).toEpochMilli());

    adapter.putPrepareOutboxRequested(
        PrepareOutboxCommand.of(
            id,
            req.getIdempotencyKey(),
            OrderOutboxType.TYPE_PREPARE_COMPENSATE.getCode(),
            payloadJson(payload)),
        Instant.now(clock));
  }

  @Override
  public void requestConfirmPaymentFailure(OrderOutboxConfirmPaymentFailureRequest req) {
    String id = generateConfirmPaymentFailureId(req.getOrderId());

    Map<String, Object> payload = new LinkedHashMap<>();
    payload.put("id", id);
    payload.put("type", OrderOutboxType.TYPE_CONFIRM_PAYMENT_FAILED.getCode());
    payload.put("status", "PENDING");
    payload.put("orderId", req.getOrderId());
    payload.put("idempotencyKey", req.getIdempotencyKey());
    payload.put("targetId", req.getTargetId());
    payload.put("orderedSub", req.getOrderedSub());
    payload.put("failureReason", req.getFailureReason());
    payload.put("createdAt", Instant.now(clock).toEpochMilli());

    adapter.putPrepareOutboxRequested(
        PrepareOutboxCommand.of(
            id,
            req.getIdempotencyKey(),
            OrderOutboxType.TYPE_CONFIRM_PAYMENT_FAILED.getCode(),
            payloadJson(payload)),
        Instant.now(clock));
  }

  private String generatePrepareCompensateId(String orderId) {
    return OrderOutboxType.TYPE_PREPARE_COMPENSATE.getCode() + "#" + orderId;
  }

  private String generateConfirmPaymentFailureId(String orderId) {
    return OrderOutboxType.TYPE_CONFIRM_PAYMENT_FAILED.getCode() + "#" + orderId;
  }

  private String payloadJson(Map<String, Object> payload) {
    try {
      return om.writeValueAsString(payload);
    } catch (Exception e) {
      throw OrderCustomException.operationFailed("Failed to serialize order outbox payload", e);
    }
  }
}
