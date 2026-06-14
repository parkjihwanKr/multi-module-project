package com.memecommerce.payment.port.export;

import com.memecommerce.payment.port.snapshot.PaymentSnapshot;
import com.memecommerce.payment.port.usecase.command.RefundPaymentCommand;

public interface PaymentRefundOutboundPortV1 {
  PaymentSnapshot refund(RefundPaymentCommand command);
}
