package com.memecommerce.payment.infra.event.export.validator;

import com.memecommerce.payment.domain.exception.PaymentCustomException;
import com.memecommerce.payment.domain.exception.PaymentExceptionCode;
import com.memecommerce.payment.port.event.export.usecase.command.MarkRefundPaymentCommand;
import java.time.Instant;

public class PaymentEventOutboundValidator {
  public void validGetPaymentWithVerById(String paymentId) {
    if (paymentId == null || paymentId.isEmpty())
      throw new PaymentCustomException(PaymentExceptionCode.INVALID_ARGUMENT);
  }

  public void validMarkRefunding(MarkRefundPaymentCommand command, Instant now) {
    if (command.getId() == null || command.getId().isBlank()) {
      throw new PaymentCustomException(PaymentExceptionCode.NOT_FOUND);
    }
    if (now == null) {
      throw new PaymentCustomException(PaymentExceptionCode.REQUIRED_FIELDS, "now");
    }
  }
}
