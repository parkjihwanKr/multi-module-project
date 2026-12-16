package com.memecommerce.payment.port.usecase.query.status;

import lombok.Getter;

public enum PaymentOutboxStatusPort {
  PENDING("PENDING"),
  PROCESSED("PROCESSED"),
  PROCESSING("PROCESSING"),
  DONE("DONE"),
  FAILED("FAILED"),
  ;

  @Getter private final String code;

  PaymentOutboxStatusPort(String code) {
    this.code = code;
  }
}
