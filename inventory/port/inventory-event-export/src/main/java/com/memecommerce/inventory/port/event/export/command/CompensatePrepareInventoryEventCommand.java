package com.memecommerce.inventory.port.event.export.command;

import com.memecommerce.common.contract.ValidationAssert;

public final class CompensatePrepareInventoryEventCommand {
  private final String orderId;
  private final String productId;
  private final String orderedSub;
  private final String idempotencyKey;
  private final long reservedQty;
  private final String inventoryAction;
  private final long appliedDelta;
  private final boolean inventoryRollbackFailed;
  private final boolean holdRollbackFailed;

  private CompensatePrepareInventoryEventCommand(
      String orderId,
      String productId,
      String orderedSub,
      String idempotencyKey,
      long reservedQty,
      String inventoryAction,
      long appliedDelta,
      boolean inventoryRollbackFailed,
      boolean holdRollbackFailed) {
    ValidationAssert.requireNonBlank("orderId", orderId);
    ValidationAssert.requireNonBlank("productId", productId);
    ValidationAssert.requireNonBlank("orderedSub", orderedSub);
    ValidationAssert.requireNonBlank("idempotencyKey", idempotencyKey);
    this.orderId = orderId;
    this.productId = productId;
    this.orderedSub = orderedSub;
    this.idempotencyKey = idempotencyKey;
    this.reservedQty = reservedQty;
    this.inventoryAction = inventoryAction;
    this.appliedDelta = appliedDelta;
    this.inventoryRollbackFailed = inventoryRollbackFailed;
    this.holdRollbackFailed = holdRollbackFailed;
  }

  public static CompensatePrepareInventoryEventCommand of(
      String orderId,
      String productId,
      String orderedSub,
      String idempotencyKey,
      long reservedQty,
      String inventoryAction,
      long appliedDelta,
      boolean inventoryRollbackFailed,
      boolean holdRollbackFailed) {
    return new CompensatePrepareInventoryEventCommand(
        orderId,
        productId,
        orderedSub,
        idempotencyKey,
        reservedQty,
        inventoryAction,
        appliedDelta,
        inventoryRollbackFailed,
        holdRollbackFailed);
  }

  public String getOrderId() {
    return orderId;
  }

  public String getProductId() {
    return productId;
  }

  public String getOrderedSub() {
    return orderedSub;
  }

  public String getIdempotencyKey() {
    return idempotencyKey;
  }

  public long getReservedQty() {
    return reservedQty;
  }

  public String getInventoryAction() {
    return inventoryAction;
  }

  public long getAppliedDelta() {
    return appliedDelta;
  }

  public boolean isInventoryRollbackFailed() {
    return inventoryRollbackFailed;
  }

  public boolean isHoldRollbackFailed() {
    return holdRollbackFailed;
  }
}
