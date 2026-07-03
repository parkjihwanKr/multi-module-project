package com.memecommerce.order.infra.refund.validator;

import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.port.refund.usecase.command.RefundSyncOrderCommand;
import java.time.Instant;

public class RefundOrderValidator {
  public void validateRefund(RefundSyncOrderCommand command, Instant now) {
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
