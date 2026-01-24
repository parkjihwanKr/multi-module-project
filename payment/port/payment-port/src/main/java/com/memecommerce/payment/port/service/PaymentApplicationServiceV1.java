package com.memecommerce.payment.port.service;

import com.memecommerce.payment.port.usecase.command.ConfirmCommand;
import com.memecommerce.payment.port.usecase.result.ConfirmTossPaymentResult;

public interface PaymentApplicationServiceV1 {
  ConfirmTossPaymentResult confirm(ConfirmCommand command);
}
