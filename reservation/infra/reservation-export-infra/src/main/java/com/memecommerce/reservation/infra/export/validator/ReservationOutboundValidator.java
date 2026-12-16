package com.memecommerce.reservation.infra.export.validator;

import com.memecommerce.reservation.domain.exception.InventoryReservationCustomException;
import com.memecommerce.reservation.domain.exception.InventoryReservationExceptionCode;
import com.memecommerce.reservation.port.export.usecase.command.HoldReservationCommand;
import com.memecommerce.reservation.port.export.usecase.command.ReleaseReservationCommand;
import java.time.Instant;

public class ReservationOutboundValidator {

  public void validateHold(HoldReservationCommand command, Instant now) {
    if (command == null) throw required("command");
    requireText("currentOrderId", command.getCurrentOrderId());
    requireText("productId", command.getProductId());
    requireText("orderedSub", command.getOrderedSub());
    requireText("idempotencyKey", command.getIdempotencyKey());
    if (command.getReserveQty() == null || command.getReserveQty() <= 0L) {
      throw new InventoryReservationCustomException(
          InventoryReservationExceptionCode.RESERVED_QTY_IS_POSITIVE);
    }
    if (command.getTtl() == null || command.getTtl().isNegative() || command.getTtl().isZero()) {
      throw required("ttl");
    }
    if (now == null) throw required("now");
  }

  public void validateRelease(ReleaseReservationCommand command, Instant now) {
    if (command == null) throw required("command");
    requireText("orderId", command.getOrderId());
    requireText("idempotencyKey", command.getIdempotencyKey());
    if (now == null) throw required("now");
  }

  public void validateOrderId(String orderId) {
    requireText("orderId", orderId);
  }

  private static void requireText(String fieldName, String value) {
    if (value == null || value.isBlank()) throw required(fieldName);
  }

  private static InventoryReservationCustomException required(String fieldName) {
    return new InventoryReservationCustomException(
        InventoryReservationExceptionCode.REQUIRED_FIELDS, fieldName);
  }
}
