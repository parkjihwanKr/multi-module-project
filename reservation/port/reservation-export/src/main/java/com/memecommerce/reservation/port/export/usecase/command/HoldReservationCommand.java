package com.memecommerce.reservation.port.export.usecase.command;

import java.time.Duration;
import lombok.Builder;
import lombok.Getter;

@Getter
public class HoldReservationCommand {
  private final String prevOrderId;
  private final String currentOrderId;
  private final String productId;
  private final Long reserveQty;
  private final Duration ttl;
  private final String orderedSub;
  private final String idempotencyKey;

  @Builder
  private HoldReservationCommand(
      String prevOrderId, String currentOrderId, String productId,
      Long reserveQty, Duration ttl, String orderedSub, String idempotencyKey) {
    this.prevOrderId = prevOrderId;
    this.currentOrderId = currentOrderId;
    this.productId = productId;
    this.reserveQty = reserveQty;
    this.ttl = ttl;
    this.orderedSub = orderedSub;
    this.idempotencyKey = idempotencyKey;
  }

  public static HoldReservationCommand of(
      String prevOrderId, String currentOrderId, String productId, Long reserveQty,
      Duration ttl, String orderedSub, String idempotencyKey) {
    return HoldReservationCommand.builder()
        .prevOrderId(prevOrderId)
        .currentOrderId(currentOrderId)
        .productId(productId)
        .reserveQty(reserveQty)
        .ttl(ttl)
        .orderedSub(orderedSub)
        .idempotencyKey(idempotencyKey)
        .build();
  }
}
