package com.memecommerce.payment.port.service;

import com.memecommerce.payment.domain.entity.Payment;
import com.memecommerce.payment.port.usecase.command.ConfirmPaymentCommand;
import com.memecommerce.payment.port.usecase.command.CreatePaymentCommand;
import com.memecommerce.payment.port.usecase.command.CreateTargetPaymentCommand;
import com.memecommerce.payment.port.usecase.command.RefundPaymentTxnCommand;
import com.memecommerce.payment.port.usecase.command.RefundTargetPaymentCommand;

public interface PaymentCommandServiceV1 {
  Payment create(CreatePaymentCommand command);
  Payment createTarget(CreateTargetPaymentCommand command);
  Payment confirmSync(ConfirmPaymentCommand command);
  void confirmAsync(String orderId, String outboxId);
  Payment refundTarget(RefundTargetPaymentCommand command);
  Payment refund(RefundPaymentTxnCommand command);
}
