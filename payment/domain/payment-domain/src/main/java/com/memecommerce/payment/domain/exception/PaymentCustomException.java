package com.memecommerce.payment.domain.exception;


import com.memecommerce.common.error.exception.BusinessException;

public class PaymentCustomException extends BusinessException {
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


