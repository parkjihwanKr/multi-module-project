package com.memecommerce.inventory.port.event.export.command;

import com.memecommerce.common.contract.ValidationAssert;

public final class RefundInventoryEventCommand {
  private final String orderId;
  private final String productId;
  private final String idempotencyKey;
  private final long quantity;

  private RefundInventoryEventCommand(
      String orderId, String productId, String idempotencyKey, long quantity) {
    ValidationAssert.requireNonBlank("orderId", orderId);
    ValidationAssert.requireNonBlank("productId", productId);
    ValidationAssert.requireNonBlank("idempotencyKey", idempotencyKey);
    ValidationAssert.requirePositive("quantity", quantity);
    this.orderId = orderId;
    this.productId = productId;
    this.idempotencyKey = idempotencyKey;
    this.quantity = quantity;
  }

  public static RefundInventoryEventCommand of(
      String orderId, String productId, String idempotencyKey, long quantity) {
    return new RefundInventoryEventCommand(orderId, productId, idempotencyKey, quantity);
  }

  public String getOrderId() {
    return orderId;
  }

  public String getProductId() {
    return productId;
  }

  public String getIdempotencyKey() {
    return idempotencyKey;
  }

  public long getQuantity() {
    return quantity;
  }
}
