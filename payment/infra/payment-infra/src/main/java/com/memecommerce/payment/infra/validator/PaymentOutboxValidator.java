package com.memecommerce.payment.infra.validator;

import com.memecommerce.payment.domain.exception.PaymentCustomException;
import com.memecommerce.payment.domain.exception.PaymentExceptionCode;
import com.memecommerce.payment.port.usecase.query.PaymentOutboxQuery;
import com.memecommerce.payment.port.usecase.query.status.PaymentOutboxStatusPort;
import java.time.Instant;

public class PaymentOutboxValidator {

  public void validId(String id) {
    if (id == null || id.isBlank())
      throw new PaymentCustomException(PaymentExceptionCode.NOT_FOUND);
  }

  public void validStatusUpdate(
      PaymentOutboxQuery query,
      PaymentOutboxStatusPort expected,
      PaymentOutboxStatusPort toStatus,
      Instant now) {
    if (query == null) throw new PaymentCustomException(PaymentExceptionCode.REQUIRED_OBJECT);
    if (expected == null)
      throw new PaymentCustomException(PaymentExceptionCode.REQUIRED_FIELDS, "expected");
    if (toStatus == null)
      throw new PaymentCustomException(PaymentExceptionCode.REQUIRED_FIELDS, "toStatus");
    if (now == null) throw new PaymentCustomException(PaymentExceptionCode.REQUIRED_FIELDS, "now");
    validId(query.getId());
    if (query.getVer() == null)
      throw new PaymentCustomException(PaymentExceptionCode.REQUIRED_FIELDS, "ver");
  }
}
