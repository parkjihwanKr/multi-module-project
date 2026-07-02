package com.memecommerce.order.port.event.service;

public interface OrderPaymentConfirmedStatusServiceV1 {
  void markStatusIfAwaitingPayment(String orderId, String nextStatus);
}
