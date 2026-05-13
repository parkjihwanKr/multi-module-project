package com.memecommerce.order.port.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class CompensatePrepareFailureCommand {
  private final String orderId;
  private final String idempotencyKey;
  private final String productId;
  private final String orderedSub;
  private final Long reservedQty;
  private final String prepareMode;
  private final String inventoryAction;
  private final long appliedDelta;
  private final boolean holdDone;
  private final boolean inventoryApplied;

  @Builder
  private CompensatePrepareFailureCommand(
      String orderId,
      String idempotencyKey,
      String productId,
      String orderedSub,
      Long reservedQty,
      String prepareMode,
      String inventoryAction,
      long appliedDelta,
      boolean holdDone,
      boolean inventoryApplied) {
    this.orderId = ValidationAssert.requireNonBlank("orderId", orderId);
    this.idempotencyKey = ValidationAssert.requireNonBlank("idempotencyKey", idempotencyKey);
    this.productId = ValidationAssert.requireNonBlank("productId", productId);
    this.orderedSub = ValidationAssert.requireNonBlank("orderedSub", orderedSub);
    this.reservedQty = ValidationAssert.requireNonNull("reservedQty", reservedQty);
    this.prepareMode = ValidationAssert.requireNonBlank("prepareMode", prepareMode);
    this.inventoryAction = ValidationAssert.requireNonBlank("inventoryAction", inventoryAction);
    this.appliedDelta = appliedDelta;
    this.holdDone = holdDone;
    this.inventoryApplied = inventoryApplied;
  }
}
