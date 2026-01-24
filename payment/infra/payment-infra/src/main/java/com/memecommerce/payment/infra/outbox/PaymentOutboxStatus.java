package com.memecommerce.payment.infra.outbox;

import lombok.Getter;

public enum PaymentOutboxStatus {
  PENDING("pending"),
  PROCESSING("processing"),
  DONE("done"),
  FAILED("failed"),
  PROCESSED("processed"); // 기존 호환 필요하면 유지(없애도 됨)

  @Getter
  private final String code;

  PaymentOutboxStatus(String code) {
    this.code = code;
  }
}
