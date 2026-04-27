package com.memecommerce.payment.port.repository;

import com.memecommerce.payment.domain.entity.Payment;
import com.memecommerce.payment.port.usecase.command.MarkRefundPaymentCommand;

public interface PaymentAtomicRepositoryV1 {
  void create(Payment payment);
  Payment markRefunding(MarkRefundPaymentCommand command);
}
