package com.memecommerce.payment.port.service;

import com.memecommerce.payment.port.usecase.outbox.ConsumePaymentOutboxCommand;

public interface PaymentEventApplicationServiceV1 {
  void consume(ConsumePaymentOutboxCommand cmd);
}
