package com.memecommerce.payment.domain.exception;

import lombok.AllArgsConstructor;
import lombok.Getter;
import software.amazon.awssdk.http.HttpStatusCode;

@Getter
@AllArgsConstructor
public enum PaymentExceptionCode {
  NOT_FOUND(
      HttpStatusCode.NOT_FOUND, "PAYMENT-001",
      "해당 결제를 찾을 수 없습니다."),

  ;

  private final int httpStatus;
  private final String errorCode;
  private final String message;
}
