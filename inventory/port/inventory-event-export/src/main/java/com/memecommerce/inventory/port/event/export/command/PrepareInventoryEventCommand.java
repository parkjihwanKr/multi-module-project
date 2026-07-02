package com.memecommerce.inventory.port.event.export.command;

import com.memecommerce.common.contract.ValidationAssert;

public final class PrepareInventoryEventCommand {
  private final String orderId;
  private final String productId;
  private final String orderedSub;
  private final String idempotencyKey;
  private final long reservedQty;
  private final String inventoryAction;
  private final long appliedDelta;

  private PrepareInventoryEventCommand(
      String orderId,
      String productId,
      String orderedSub,
      String idempotencyKey,
      long reservedQty,
      String inventoryAction,
      long appliedDelta) {
    ValidationAssert.requireNonBlank("orderId", orderId);
    ValidationAssert.requireNonBlank("productId", productId);
    ValidationAssert.requireNonBlank("orderedSub", orderedSub);
    ValidationAssert.requireNonBlank("idempotencyKey", idempotencyKey);
    ValidationAssert.requireNonBlank("inventoryAction", inventoryAction);
    ValidationAssert.requirePositive("reservedQty", reservedQty);
    ValidationAssert.requirePositive("appliedDelta", appliedDelta);
    this.orderId = orderId;
    this.productId = productId;
    this.orderedSub = orderedSub;
    this.idempotencyKey = idempotencyKey;
    this.reservedQty = reservedQty;
    this.inventoryAction = inventoryAction;
    this.appliedDelta = appliedDelta;
  }

  public static PrepareInventoryEventCommand of(
      String orderId,
      String productId,
      String orderedSub,
      String idempotencyKey,
      long reservedQty,
      String inventoryAction,
      long appliedDelta) {
    return new PrepareInventoryEventCommand(
        orderId, productId, orderedSub, idempotencyKey, reservedQty, inventoryAction, appliedDelta);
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
}
