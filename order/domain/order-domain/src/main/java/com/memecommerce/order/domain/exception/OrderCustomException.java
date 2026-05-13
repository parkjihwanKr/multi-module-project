package com.memecommerce.order.domain.exception;

import com.memecommerce.common.error.exception.BusinessException;

public class OrderCustomException extends BusinessException {
  private final OrderExceptionCode code;
  public OrderCustomException(OrderExceptionCode code) {
    super(code.getErrorCode(), code.getMessage(), code.getHttpStatus());
    this.code = code;
  }

  public OrderCustomException(OrderExceptionCode code, String customMessage) {
    super(code.getErrorCode(), customMessage, code.getHttpStatus());
    this.code = code;
  }

  public OrderExceptionCode getCode() {
    return code;
  }
}

