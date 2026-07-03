package com.memecommerce.order.infra.cancel.validator;

import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.port.cancel.usecase.command.CancelTxnCommand;
import java.time.Instant;

public class CancelOrderValidator {
  public void validateCancel(CancelTxnCommand command, Instant now) {
    requireCommand(command, now);
  }

  private void requireCommand(Object command, Instant now) {
    if (command == null) {
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
    if (now == null) {
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
  }
}
