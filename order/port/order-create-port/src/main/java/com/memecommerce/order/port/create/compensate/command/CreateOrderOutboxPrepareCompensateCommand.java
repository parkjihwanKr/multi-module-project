package com.memecommerce.order.port.create.compensate.command;

import lombok.Builder;
import lombok.Getter;

@Getter
public final class CreateOrderOutboxPrepareCompensateCommand {
  private final String orderId;
  private final String idempotencyKey;
  private final String targetId;
  private final String orderedSub;
  private final Long reservedQty;
  private final String prepareMode;
  private final String inventoryAction;
  private final long appliedDelta;
  private final boolean holdDone;
  private final boolean inventoryApplied;
  private final boolean invRollbackFailed;
  private final boolean holdRollbackFailed;

  @Builder
  private CreateOrderOutboxPrepareCompensateCommand(
      String orderId,
      String idempotencyKey,
      String targetId,
      String orderedSub,
      Long reservedQty,
      String prepareMode,
      String inventoryAction,
      long appliedDelta,
      boolean holdDone,
      boolean inventoryApplied,
      boolean invRollbackFailed,
      boolean holdRollbackFailed) {
    this.orderId = orderId;
    this.idempotencyKey = idempotencyKey;
    this.targetId = targetId;
    this.orderedSub = orderedSub;
    this.reservedQty = reservedQty;
    this.prepareMode = prepareMode;
    this.inventoryAction = inventoryAction;
    this.appliedDelta = appliedDelta;
    this.holdDone = holdDone;
    this.inventoryApplied = inventoryApplied;
    this.invRollbackFailed = invRollbackFailed;
    this.holdRollbackFailed = holdRollbackFailed;
  }

  public static CreateOrderOutboxPrepareCompensateCommand of(
      String orderId,
      String idempotencyKey,
      String targetId,
      String orderedSub,
      Long reservedQty,
      String prepareMode,
      String inventoryAction,
      long appliedDelta,
      boolean holdDone,
      boolean inventoryApplied,
      boolean invRollbackFailed,
      boolean holdRollbackFailed) {
    return CreateOrderOutboxPrepareCompensateCommand.builder()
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
