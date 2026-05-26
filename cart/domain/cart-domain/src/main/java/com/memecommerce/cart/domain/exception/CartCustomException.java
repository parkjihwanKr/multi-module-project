package com.memecommerce.cart.domain.exception;

import com.memecommerce.common.error.exception.BusinessException;

public class CartCustomException extends BusinessException {
  private final CartExceptionCode code;
  public CartCustomException(CartExceptionCode code) {
    super(code.getErrorCode(), code.getMessage(), code.getHttpStatus());
    this.code = code;
  }

  public CartCustomException(CartExceptionCode code, String customMessage) {
    super(code.getErrorCode(), customMessage, code.getHttpStatus());
    this.code = code;
  }

  public CartExceptionCode getCode() {
    return code;
  }
}
