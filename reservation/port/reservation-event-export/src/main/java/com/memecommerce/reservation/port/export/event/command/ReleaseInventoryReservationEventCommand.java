package com.memecommerce.reservation.port.export.event.command;

import lombok.Builder;
import lombok.Getter;

@Getter
public final class ReleaseInventoryReservationEventCommand {
  private final String orderId;
  private final String productId;
  private final String orderedSub;
  private final String idempotencyKey;
  private final long quantity;

  @Builder
  private ReleaseInventoryReservationEventCommand(
      String orderId, String productId, String orderedSub, String idempotencyKey, long quantity) {
    this.orderId = orderId;
    this.productId = productId;
    this.orderedSub = orderedSub;
    this.idempotencyKey = idempotencyKey;
    this.quantity = quantity;
  }

  public static ReleaseInventoryReservationEventCommand of(
      String orderId, String productId, String orderedSub, String idempotencyKey, long quantity) {
    return ReleaseInventoryReservationEventCommand.builder()
        .orderId(orderId)
        .productId(productId)
        .orderedSub(orderedSub)
        .idempotencyKey(idempotencyKey)
        .quantity(quantity)
        .build();
  }
}
