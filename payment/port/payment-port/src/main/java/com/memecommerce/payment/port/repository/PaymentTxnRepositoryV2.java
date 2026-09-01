package com.memecommerce.payment.port.repository;

import com.memecommerce.payment.domain.entity.Payment;
import com.memecommerce.payment.port.usecase.command.RefundPaymentTxnCommand;

public interface PaymentTxnRepositoryV2 {
  void createTarget(Payment payment);
  void confirmSync(Payment payment);
  void confirmAsync(String orderId, String outboxId);
  Payment refund(RefundPaymentTxnCommand cmd);
}
