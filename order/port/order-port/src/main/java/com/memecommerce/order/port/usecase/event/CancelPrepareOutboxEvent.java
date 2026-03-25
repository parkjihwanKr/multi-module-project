package com.memecommerce.order.port.usecase.event;

public class CancelPrepareOutboxEvent {
  private final String outboxId;
  private final String orderId;
  private final String productId;
  private final Long quantity;
  private final String orderedSub;
  private final String idempotencyKey;

  public CancelPrepareOutboxEvent(
      String outboxId, String orderId, String productId, Long quantity, String orderedSub, String idempotencyKey) {
    this.outboxId = outboxId;
    this.orderId = orderId;
    this.productId = productId;
    this.quantity = quantity;
    this.orderedSub = orderedSub;
    this.idempotencyKey = idempotencyKey;
  }

  public String getOutboxId() { return outboxId; }
  public String getOrderId() { return orderId; }
  public String getProductId() { return productId; }
  public Long getQuantity() { return quantity; }
  public String getOrderedSub() { return orderedSub; }
  public String getIdempotencyKey() { return idempotencyKey; }
}
