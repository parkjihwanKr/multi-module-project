package com.memecommerce.payment.port.event.export.service;

import com.memecommerce.payment.port.event.export.usecase.command.RefundPaymentEventCommand;

public interface PaymentEventOutboundPortV1 {
  void refund(RefundPaymentEventCommand command);
}
