package com.memecommerce.order.port.usecase.event;

import com.memecommerce.common.domain.DomainAssert;
import com.memecommerce.order.domain.OrderAssert;
import com.memecommerce.order.port.usecase.txn.command.PrepareTxnCommand.PrepareMode;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class OrderOutboxPrepareCompensateRequest {
  private final String orderId;
  private final String idempotencyKey;
  private final String productId;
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
      String orderId, String idempotencyKey,
      String productId, String orderedSub, Long reservedQty, PrepareMode prepareMode,
      String inventoryAction,
      long appliedDelta, boolean holdDone, boolean inventoryApplied,
      boolean invRollbackFailed, boolean holdRollbackFailed) {

    DomainAssert.requireNonBlank("orderId", orderId);
    OrderAssert.requireIdempotencyKey("idempotencyKey", idempotencyKey);
    DomainAssert.requireNonBlank("orderedSub", orderedSub);
    DomainAssert.requireNonBlank("productId", productId);
    DomainAssert.requireNonNull("reservedQty", reservedQty);
    DomainAssert.requireNonNull("prepareMode", prepareMode);
    DomainAssert.requireNonBlank("inventoryAction", inventoryAction);

    this.orderId = orderId;
    this.idempotencyKey = OrderAssert.requireIdempotencyKey("idempotencyKey", idempotencyKey);
    this.orderedSub = orderedSub;
    this.productId = productId;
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
      String orderId, String idempotencyKey,
      String productId, String orderedSub, Long reservedQty, PrepareMode prepareMode,
      String inventoryAction,
      long appliedDelta, boolean holdDone, boolean inventoryApplied,
      boolean invRollbackFailed, boolean holdRollbackFailed) {

    return OrderOutboxPrepareCompensateRequest.builder()
        .orderId(orderId)
        .idempotencyKey(idempotencyKey)
        .productId(productId)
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
