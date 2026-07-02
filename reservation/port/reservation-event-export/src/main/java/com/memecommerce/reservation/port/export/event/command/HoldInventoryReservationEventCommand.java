package com.memecommerce.reservation.port.export.event.command;

import java.time.Duration;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class HoldInventoryReservationEventCommand {
  private final String orderId;
  private final String productId;
  private final String orderedSub;
  private final String idempotencyKey;
  private final long quantity;
  private final Duration ttl;

  @Builder
  private HoldInventoryReservationEventCommand(
      String orderId,
      String productId,
      Long quantity,
      Duration ttl,
      String orderedSub,
      String idempotencyKey) {
    this.orderId = orderId;
    this.productId = productId;
    this.quantity = quantity == null ? 0L : quantity;
    this.ttl = ttl;
    this.orderedSub = orderedSub;
    this.idempotencyKey = idempotencyKey;
  }

  public static HoldInventoryReservationEventCommand of(
      String orderId,
      String productId,
      Long quantity,
      Duration ttl,
      String orderedSub,
      String idempotencyKey) {
    return HoldInventoryReservationEventCommand.builder()
        .orderId(orderId)
        .productId(productId)
        .quantity(quantity)
        .ttl(ttl)
        .orderedSub(orderedSub)
        .idempotencyKey(idempotencyKey)
        .build();
  }
}
