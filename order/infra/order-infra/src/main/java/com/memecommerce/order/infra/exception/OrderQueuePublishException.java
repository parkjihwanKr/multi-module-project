package com.memecommerce.order.infra.exception;

import com.memecommerce.common.domain.exception.DomainException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;

public class OrderQueuePublishException extends DomainException {
  private final OrderExceptionCode code;
  public OrderQueuePublishException(OrderExceptionCode code) {
    super(code.getErrorCode(), code.getMessage(), code.getHttpStatus());
    this.code = code;
  }
}