package com.memecommerce.payment.infra.publisher;

public class OrderPaidEvent {
  private final String orderId;
  private final String paymentId;
  private final String outboxId;

  private OrderPaidEvent(String orderId, String paymentId, String outboxId) {
    this.orderId = orderId;
    this.paymentId = paymentId;
    this.outboxId = outboxId;
  }

  public static OrderPaidEvent of(String orderId, String paymentId, String outboxId) {
    return new OrderPaidEvent(orderId, paymentId, outboxId);
  }

  public String getOrderId() { return orderId; }
  public String getPaymentId() { return paymentId; }
  public String getOutboxId() { return outboxId; }
}
