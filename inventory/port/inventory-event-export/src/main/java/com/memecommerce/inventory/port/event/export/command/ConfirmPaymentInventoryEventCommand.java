package com.memecommerce.inventory.port.event.export.command;

import com.memecommerce.common.contract.ValidationAssert;

public final class ConfirmPaymentInventoryEventCommand {
  private final String orderId;
  private final String productId;
  private final String orderedSub;
  private final String idempotencyKey;
  private final long quantity;

  private ConfirmPaymentInventoryEventCommand(
      String orderId, String productId, String orderedSub, String idempotencyKey, long quantity) {
    ValidationAssert.requireNonBlank("orderId", orderId);
    ValidationAssert.requireNonBlank("productId", productId);
    ValidationAssert.requireNonBlank("orderedSub", orderedSub);
    ValidationAssert.requireNonBlank("idempotencyKey", idempotencyKey);
    ValidationAssert.requirePositive("quantity", quantity);
    this.orderId = orderId;
    this.productId = productId;
    this.orderedSub = orderedSub;
    this.idempotencyKey = idempotencyKey;
    this.quantity = quantity;
  }

  public static ConfirmPaymentInventoryEventCommand of(
      String orderId, String productId, String orderedSub, String idempotencyKey, long quantity) {
    return new ConfirmPaymentInventoryEventCommand(
        orderId, productId, orderedSub, idempotencyKey, quantity);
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

  public long getQuantity() {
    return quantity;
  }
}
