package com.memecommerce.order.domain.exception;

import com.memecommerce.common.exception.CustomException;

public class OrderCustomException extends CustomException {
  public OrderCustomException(OrderExceptionCode e){
    super(e.getHttpStatus(), e.getErrorCode(), e.getMessage());
  }

  public OrderCustomException(OrderExceptionCode e, String customMessage){
    super(e.getHttpStatus(), e.getErrorCode(), customMessage);
  }
}
