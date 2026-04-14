package com.memecommerce.payment.domain.exception;


import com.memecommerce.common.domain.exception.DomainException;

public class PaymentCustomException extends DomainException {
  private final PaymentExceptionCode code;
  public PaymentExceptionCode getCode(){
    return code;
  }
  public PaymentCustomException(PaymentExceptionCode code){
      super(code.getErrorCode(), code.getMessage(), code.getHttpStatus());
      this.code = code;
  }

  public PaymentCustomException(PaymentExceptionCode code, String customMessage){
    super(code.getErrorCode(), code.getMessage() + customMessage, code.getHttpStatus());
    this.code = code;
  }
}

