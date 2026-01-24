package com.memecommerce.order.domain.exception;

import com.memecommerce.common.error.BaseException;

public class OrderCustomException extends BaseException {
  private final OrderExceptionCode code;
  public OrderCustomException(OrderExceptionCode code) {
    super(code.getErrorCode(), code.getMessage());
    this.code = code;
  }

  public OrderCustomException(OrderExceptionCode code, String customMessage) {
    super(code.getErrorCode(), customMessage);
    this.code = code;
  }

  public OrderExceptionCode getCode() {
    return code;
  }
}
