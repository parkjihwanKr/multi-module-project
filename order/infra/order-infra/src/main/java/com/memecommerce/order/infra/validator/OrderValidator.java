package com.memecommerce.order.infra.validator;

import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import java.time.Instant;

public class OrderValidator {

  public void validDeleteOrRestore(String id, Instant now){
    if (id == null || id.isEmpty())
      throw new OrderCustomException(OrderExceptionCode.NOT_FOUND);
  }
}
