package com.memecommerce.payment.infra.export.validator;

import com.memecommerce.payment.domain.exception.PaymentCustomException;
import com.memecommerce.payment.domain.exception.PaymentExceptionCode;
import com.memecommerce.payment.port.export.usecase.command.MarkRefundPaymentCommand;
import java.time.Instant;

public class PaymentOutboundValidator {

  public void validGetPaymentWithVerById(String paymentId) {
    if (paymentId == null || paymentId.isEmpty())
      throw new PaymentCustomException(PaymentExceptionCode.INVALID_ARGUMENT);
  }

  public void validMarkRefunding(MarkRefundPaymentCommand command, Instant now){

  }
}
