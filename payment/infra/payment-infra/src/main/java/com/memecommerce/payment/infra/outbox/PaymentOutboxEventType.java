package com.memecommerce.payment.infra.outbox;

import lombok.Getter;

public enum PaymentOutboxEventType {
  PAYMENT_CONFIRMED("payment_confirmed"),;

  @Getter
  private final String code;
  PaymentOutboxEventType(String code){
    this.code = code;
  }
}
