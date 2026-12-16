package com.memecommerce.reservation.port.export.usecase.command;

import lombok.Builder;
import lombok.Getter;

@Getter
public class ReleaseReservationCommand {
  private final String orderId;
  private final String idempotencyKey;

  @Builder
  private ReleaseReservationCommand(String orderId, String idempotencyKey) {
    this.orderId = orderId;
    this.idempotencyKey = idempotencyKey;
  }

  public static ReleaseReservationCommand of(String orderId, String idempotencyKey) {
    return ReleaseReservationCommand.builder()
        .orderId(orderId)
        .idempotencyKey(idempotencyKey)
        .build();
  }
}
