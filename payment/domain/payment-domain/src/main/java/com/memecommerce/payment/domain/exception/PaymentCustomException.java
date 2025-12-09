package com.memecommerce.payment.domain.exception;


import com.memecommerce.common.exception.CustomException;

public class PaymentCustomException extends CustomException {
  public PaymentCustomException(PaymentExceptionCode e){
      super(e.getHttpStatus(), e.getErrorCode(), e.getMessage());
  }
}

