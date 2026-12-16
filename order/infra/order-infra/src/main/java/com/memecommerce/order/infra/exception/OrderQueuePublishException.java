package com.memecommerce.order.infra.exception;

import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;

public class OrderQueuePublishException extends BusinessException {
  private final OrderExceptionCode code;

  public OrderQueuePublishException(OrderExceptionCode code) {
    super(code.getErrorCode(), code.getMessage(), code.getHttpStatus());
    this.code = code;
  }
}
