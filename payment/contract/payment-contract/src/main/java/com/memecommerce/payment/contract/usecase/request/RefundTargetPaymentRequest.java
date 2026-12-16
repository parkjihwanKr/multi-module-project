package com.memecommerce.payment.contract.usecase.request;

import lombok.Builder;

public class RefundTargetPaymentRequest {
  private final String id;

  @Builder
  public RefundTargetPaymentRequest(String id) {
    this.id = id;
  }

  public static RefundTargetPaymentRequest of() {
    return RefundTargetPaymentRequest.builder().build();
  }
}
