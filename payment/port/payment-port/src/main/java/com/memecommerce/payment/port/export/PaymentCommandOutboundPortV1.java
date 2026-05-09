package com.memecommerce.payment.port.export;

import com.memecommerce.payment.port.snapshot.PaymentSnapshot;
import com.memecommerce.payment.port.usecase.command.RefundPaymentCommand;
import com.memecommerce.payment.port.usecase.command.UpdateRefundPaymentCommand;

// ?몃? BC ?덉뿉??Snapshot 諛섑솚
public interface PaymentCommandOutboundPortV1 {
  PaymentSnapshot refund(RefundPaymentCommand command);
  PaymentSnapshot updateRefund(UpdateRefundPaymentCommand command);
}
