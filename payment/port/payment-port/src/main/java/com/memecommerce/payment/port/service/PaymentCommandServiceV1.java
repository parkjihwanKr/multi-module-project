package com.memecommerce.payment.port.service;

import com.memecommerce.payment.domain.entity.Payment;
import com.memecommerce.payment.port.usecase.command.ConfirmPaymentCommand;
import com.memecommerce.payment.port.usecase.command.CreatePaymentCommand;
import com.memecommerce.payment.port.usecase.command.CreateTargetPaymentCommand;
import com.memecommerce.payment.port.usecase.command.RefundPaymentTxnCommand;

public interface PaymentCommandServiceV1 {
  Payment create(CreatePaymentCommand command);

  Payment createTarget(CreateTargetPaymentCommand command);

  Payment confirmSync(ConfirmPaymentCommand command);

  void confirmAsync(String orderId, String outboxId);

  Payment refund(RefundPaymentTxnCommand command);
}
