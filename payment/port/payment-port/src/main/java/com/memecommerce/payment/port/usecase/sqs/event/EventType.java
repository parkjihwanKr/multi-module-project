package com.memecommerce.payment.port.usecase.sqs.event;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.payment.domain.exception.PaymentCustomException;
import com.memecommerce.payment.domain.exception.PaymentExceptionCode;

public enum EventType {
  PAYMENT_CONFIRMED("PAYMENT_CONFIRMED"),
  PAYMENT_REFUNDED("PAYMENT_REFUNDED"),
  PAYMENT_CANCELED("PAYMENT_CANCELED");

  private final String code;

  EventType(String code) {
    this.code = code;
  }

  public String getCode() {
    return code;
  }

  public static EventType from(String raw) {
    ValidationAssert.requireNonBlank("eventType", raw);
    try {
      return EventType.valueOf(raw.trim());
    } catch (IllegalArgumentException e) {
      throw new PaymentCustomException(
          PaymentExceptionCode.NOT_EXIST_EVENT_TYPE, "Unsupported eventType: " + raw);
    }
  }
}
