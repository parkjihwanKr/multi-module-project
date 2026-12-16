package com.memecommerce.order.port.consumer.event.outbound;

public record PaymentReconciliationSnapshot(
    String orderId, String paymentKey, String status, Long amount, String currency,
    String method, String approvedAt, String receipt) {
  public static PaymentReconciliationSnapshot of(
      String orderId, String paymentKey, String status, Long amount, String currency,
      String method, String approvedAt, String receipt) {
    return new PaymentReconciliationSnapshot(
        orderId, paymentKey, status, amount, currency, method, approvedAt, receipt);
  }
}
