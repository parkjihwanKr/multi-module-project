package com.memecommerce.payment.infra.outbox;

import com.memecommerce.payment.domain.exception.PaymentCustomException;
import com.memecommerce.payment.domain.exception.PaymentExceptionCode;
import java.util.Set;
import lombok.Getter;

public enum PaymentOutboxEventType {
  PAYMENT_CONFIRMED("payment_confirmed"),
  PAYMENT_REFUND_REQUESTED("payment_refund_requested"),
  ORDER_REFUND_COMPLETED("order_refund_completed");

  @Getter private final String code;

  PaymentOutboxEventType(String code) {
    this.code = code;
  }

  public static PaymentOutboxEventType from(String code) {
    Set<PaymentOutboxEventType> paymentOutboxEventTypeSet =
        Set.of(PAYMENT_CONFIRMED, PAYMENT_REFUND_REQUESTED, ORDER_REFUND_COMPLETED);
    for (PaymentOutboxEventType type : paymentOutboxEventTypeSet) {
      if (type.getCode().equals(code)) return type;
    }
    throw new PaymentCustomException(PaymentExceptionCode.NOT_EXIST_EVENT_TYPE);
  }
}
