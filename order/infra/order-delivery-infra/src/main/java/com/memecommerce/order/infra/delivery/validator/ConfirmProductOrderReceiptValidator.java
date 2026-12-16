package com.memecommerce.order.infra.delivery.validator;

import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.port.delivery.usecase.command.ConfirmProductOrderReceiptCommand;
import java.time.Instant;

public class ConfirmProductOrderReceiptValidator {
  public void validate(ConfirmProductOrderReceiptCommand command, Instant confirmedAt) {
    if (command == null || confirmedAt == null) {
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
  }
}
