package com.memecommerce.order.infra.prepare.validator;

import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.port.service.prepare.usecase.command.DraftPrepareCommand;
import java.time.Instant;

public class PrepareOrderValidator {
  public void validatePrepare(DraftPrepareCommand command, Instant now) {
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

  public void validateExistingOrder(String targetId, String orderedSub) {
    if (targetId == null || targetId.isBlank()) {
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
    if (orderedSub == null || orderedSub.isBlank()) {
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
  }

}
