package com.memecommerce.payment.port.export;

import com.memecommerce.payment.port.snapshot.PaymentSnapshot;
import com.memecommerce.payment.port.usecase.command.RefundPaymentCommand;

// 외부 BC 안에서 Snapshot 반환
public interface PaymentCommandOutboundPortV1 {
  PaymentSnapshot refund(RefundPaymentCommand command);
}
