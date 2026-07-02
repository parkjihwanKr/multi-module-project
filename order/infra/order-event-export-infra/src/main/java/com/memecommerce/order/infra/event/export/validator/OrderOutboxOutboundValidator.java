package com.memecommerce.order.infra.event.export.validator;

import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.export.event.usecase.command.PutPaymentConfirmedOrderOutboxCommand;
import java.time.Instant;

public class OrderOutboxOutboundValidator {
  public void validatePaymentConfirmedOutbox(PutPaymentConfirmedOrderOutboxCommand command, Instant now) {
    requireCommand(command, now);
    requireNonBlank(command.getOrderId());
    requireNonBlank(command.getIdempotencyKey());
    requireNonBlank(command.getTargetId());
    requireNonBlank(command.getOrderedSub());
    requireNonBlank(command.getPaymentId());
    requireNonBlank(command.getPaymentKey());
    requireNonBlank(command.getCurrency());
    if (command.getProductQty() == null || command.getProductQty() <= 0) {
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
    if (command.getAmount() == null || command.getAmount() <= 0) {
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
  }

  private void requireCommand(Object command, Instant now) {
    if (command == null) {
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
    if (now == null) {
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
  }

  private void requireNonBlank(String value) {
    if (value == null || value.isBlank()) {
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
  }
}
