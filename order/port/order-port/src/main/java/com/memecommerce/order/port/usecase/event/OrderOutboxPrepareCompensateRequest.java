package com.memecommerce.order.port.usecase.event;

import com.memecommerce.order.domain.OrderAssert;
import com.memecommerce.order.port.usecase.txn.command.PrepareTxnCommand.PrepareMode;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class OrderOutboxPrepareCompensateRequest {
  private final String orderId;
  private final String idempotencyKey;
  private final String targetId;
  private final String orderedSub;
  private final Long reservedQty;
  private final PrepareMode prepareMode;
  private final String inventoryAction;

  private final long appliedDelta;
  private final boolean holdDone;
  private final boolean inventoryApplied;
  private final boolean invRollbackFailed;
  private final boolean holdRollbackFailed;

  private OrderOutboxPrepareCompensateRequest(
      String orderId,
      String idempotencyKey,
      String targetId,
      String orderedSub,
      Long reservedQty,
      PrepareMode prepareMode,
      String inventoryAction,
      long appliedDelta,
      boolean holdDone,
      boolean inventoryApplied,
      boolean invRollbackFailed,
      boolean holdRollbackFailed) {
    OrderAssert.requireIdempotencyKey("idempotencyKey", idempotencyKey);

    this.orderId = orderId;
    this.idempotencyKey = OrderAssert.requireIdempotencyKey("idempotencyKey", idempotencyKey);
    this.orderedSub = orderedSub;
    this.targetId = targetId;
    this.reservedQty = reservedQty;
    this.prepareMode = prepareMode;
    this.inventoryAction = inventoryAction;

    this.appliedDelta = appliedDelta;
    this.holdDone = holdDone;
    this.inventoryApplied = inventoryApplied;
    this.invRollbackFailed = invRollbackFailed;
    this.holdRollbackFailed = holdRollbackFailed;
  }

  public static OrderOutboxPrepareCompensateRequest of(
      String orderId,
      String idempotencyKey,
      String targetId,
      String orderedSub,
      Long reservedQty,
      PrepareMode prepareMode,
      String inventoryAction,
      long appliedDelta,
      boolean holdDone,
      boolean inventoryApplied,
      boolean invRollbackFailed,
      boolean holdRollbackFailed) {

    return OrderOutboxPrepareCompensateRequest.builder()
        .orderId(orderId)
        .idempotencyKey(idempotencyKey)
        .targetId(targetId)
        .orderedSub(orderedSub)
        .reservedQty(reservedQty)
        .prepareMode(prepareMode)
        .inventoryAction(inventoryAction)
        .appliedDelta(appliedDelta)
        .holdDone(holdDone)
        .inventoryApplied(inventoryApplied)
        .invRollbackFailed(invRollbackFailed)
        .holdRollbackFailed(holdRollbackFailed)
        .build();
  }
}
