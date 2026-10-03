package com.memecommerce.order.infra.delivery.validator;

import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.port.delivery.usecase.command.CompleteProductOrderCommand;
import java.time.Instant;

public class CompleteProductOrderValidator {
  public void validate(CompleteProductOrderCommand command, Instant completedAt) {
    if (command == null || completedAt == null) {
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
  }
}
