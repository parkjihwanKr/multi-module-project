package com.memecommerce.common.exception;

import com.memecommerce.common.domain.DomainType;

public class GlobalCustomException extends CustomException{
  public GlobalCustomException(GlobalExceptionCode e){
    super(e.getHttpStatus(), e.getErrorCode(), e.getMessage());
  }

  public GlobalCustomException(GlobalExceptionCode e, String customMessage){
    super(e.getHttpStatus(), e.getErrorCode(), customMessage);
  }

  /* validation error */
  public GlobalCustomException(GlobalExceptionCode e, String customErrorCode, String customMessage){
    super(e.getHttpStatus(), customErrorCode, customMessage);
  }
}
