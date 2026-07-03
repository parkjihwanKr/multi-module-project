package com.memecommerce.payment.infra.export.validator;

import com.memecommerce.payment.domain.exception.PaymentCustomException;
import com.memecommerce.payment.domain.exception.PaymentExceptionCode;
import java.time.Instant;

public class PaymentOutboundValidator {

  public void validGetPaymentWithVerById(String paymentId) {
    if (paymentId == null || paymentId.isEmpty())
      throw new PaymentCustomException(PaymentExceptionCode.INVALID_ARGUMENT);
  }

  public void validMarkRefunding(String paymentId, Instant now) {
    if (paymentId == null || paymentId.isBlank()) {
      throw new PaymentCustomException(PaymentExceptionCode.NOT_FOUND);
    }
    if (now == null) {
      throw new PaymentCustomException(PaymentExceptionCode.REQUIRED_FIELDS, "now");
    }
  }
}
