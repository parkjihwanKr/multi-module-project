package com.memecommerce.order.infra.query.validator;

import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;

public class OrderQueryValidator {
  public void validateFindById(String id) {
    validateId("id", id);
  }

  public void validatePageRequest(String ownerFieldName, String ownerValue, Object pageRequest) {
    if (ownerValue == null || ownerValue.isBlank()) {
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
    if (pageRequest == null) {
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
  }

  public void validateId(String fieldName, String id) {
    if (id == null || id.isBlank()) {
      throw new OrderCustomException(OrderExceptionCode.NOT_FOUND);
    }
  }
}
