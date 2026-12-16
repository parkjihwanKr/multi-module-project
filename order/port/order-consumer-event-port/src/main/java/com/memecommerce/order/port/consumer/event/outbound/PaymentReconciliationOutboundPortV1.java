package com.memecommerce.order.port.consumer.event.outbound;

import java.util.Optional;

/** 주문 만료 시 진행 중인 결제의 승인 결과를 조회하고 확정한다. */
public interface PaymentReconciliationOutboundPortV1 {
  Optional<PaymentReconciliationSnapshot> lookup(String provider, String paymentKey);

  void confirm(String orderId, String idempotencyKey, String provider,
      long amount, PaymentReconciliationSnapshot payment);
}
