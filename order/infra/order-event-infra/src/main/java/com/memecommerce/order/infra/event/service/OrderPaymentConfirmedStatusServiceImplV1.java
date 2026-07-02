package com.memecommerce.order.infra.event.service;

import com.memecommerce.order.infra.event.repository.OrderDdbAdapterV1;
import com.memecommerce.order.port.event.service.OrderPaymentConfirmedStatusServiceV1;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class OrderPaymentConfirmedStatusServiceImplV1
    implements OrderPaymentConfirmedStatusServiceV1 {

  private final OrderDdbAdapterV1 adapter;

  @Override
  public void markStatusIfAwaitingPayment(String orderId, String nextStatus) {
    adapter.markStatusIfAwaitingPayment(orderId, nextStatus);
  }
}
