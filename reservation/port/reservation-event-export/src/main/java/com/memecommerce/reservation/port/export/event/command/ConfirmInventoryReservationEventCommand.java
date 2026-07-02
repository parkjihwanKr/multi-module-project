package com.memecommerce.reservation.port.export.event.command;

import lombok.Builder;
import lombok.Getter;

@Getter
public final class ConfirmInventoryReservationEventCommand {
  private final String orderId;
  private final String idempotencyKey;
  private final long quantity;

  @Builder
  private ConfirmInventoryReservationEventCommand(
      String orderId, String idempotencyKey, long quantity) {
    this.orderId = orderId;
    this.idempotencyKey = idempotencyKey;
    this.quantity = quantity;
  }

  public static ConfirmInventoryReservationEventCommand of(
      String orderId, String idempotencyKey, long quantity) {
    return ConfirmInventoryReservationEventCommand.builder()
        .orderId(orderId)
        .idempotencyKey(idempotencyKey)
        .quantity(quantity)
        .build();
  }
}
