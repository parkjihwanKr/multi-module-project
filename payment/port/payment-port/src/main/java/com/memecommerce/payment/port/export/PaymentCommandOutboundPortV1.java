package com.memecommerce.payment.port.export;

import com.memecommerce.payment.port.snapshot.PaymentSnapshot;
import com.memecommerce.payment.port.usecase.command.ConfirmPaymentCommand;
import com.memecommerce.payment.port.usecase.command.CreatePaymentCommand;
import com.memecommerce.payment.port.usecase.command.CreateTargetPaymentCommand;
import com.memecommerce.payment.port.usecase.command.RefundPaymentCommand;
import com.memecommerce.payment.port.usecase.command.RefundTargetPaymentCommand;
import com.memecommerce.payment.port.usecase.command.UpdateRefundPaymentCommand;

public interface PaymentCommandOutboundPortV1 {
  PaymentSnapshot refund(RefundPaymentCommand command);
  PaymentSnapshot updateRefund(UpdateRefundPaymentCommand command);
  PaymentSnapshot create(CreatePaymentCommand command);
  PaymentSnapshot createTarget(CreateTargetPaymentCommand command);
  PaymentSnapshot confirmSync(ConfirmPaymentCommand command);
  PaymentSnapshot refundTarget(RefundTargetPaymentCommand command);
}
