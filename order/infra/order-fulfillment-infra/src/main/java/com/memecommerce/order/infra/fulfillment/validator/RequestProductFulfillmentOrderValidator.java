package com.memecommerce.order.infra.fulfillment.validator;

import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.port.fulfillment.usecase.command.RequestProductFulfillmentCommand;
import com.memecommerce.order.port.fulfillment.usecase.command.ShipProductOrderCommand;
import java.time.Instant;

public class RequestProductFulfillmentOrderValidator {
  public void validateRequest(RequestProductFulfillmentCommand command, Instant requestedAt) {
    if (command == null || requestedAt == null) {
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
    requireNonBlank(command.orderId());
    requireNonBlank(command.sellerSub());
    requireNonBlank(command.idempotencyKey());
  }

  public void validateOrderId(String orderId) {
    requireNonBlank(orderId);
  }

  public void validateShip(ShipProductOrderCommand command, Instant shippedAt) {
    if (command == null || shippedAt == null) {
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
    requireNonBlank(command.getOrderId());
    requireNonBlank(command.getSellerSub());
    requireNonBlank(command.getIdempotencyKey());
  }

  private void requireNonBlank(String value) {
    if (value == null || value.isBlank()) {
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
  }
}
