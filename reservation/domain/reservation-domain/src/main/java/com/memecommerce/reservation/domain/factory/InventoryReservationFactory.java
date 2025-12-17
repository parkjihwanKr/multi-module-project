package com.memecommerce.reservation.domain.factory;

import com.memecommerce.reservation.domain.converter.CreateInventoryReservationSpec;
import com.memecommerce.reservation.domain.entity.InventoryReservation;
import com.memecommerce.reservation.domain.entity.InventoryReservationStatus;
import java.time.Clock;
import java.time.Instant;
import java.util.Objects;

public final class InventoryReservationFactory {
  public InventoryReservationFactory(Clock clock) {
    this.clock = Objects.requireNonNull(clock);
  }
  private final Clock clock;

  public InventoryReservation holdFrom(CreateInventoryReservationSpec spec) {
    Instant now = Instant.now(clock);

    return InventoryReservation.Builder.builder()
        .reservationId(spec.getOrderId()) // orderId = reservationId
        .orderId(spec.getOrderId())
        .productId(spec.getProductId())
        .quantity(spec.getQuantity())
        .orderedSub(spec.getOrderedSub())
        .idempotencyKey(spec.getIdempotencyKey())
        .status(InventoryReservationStatus.HELD)
        .createdAt(now)
        .expiresAt(now)
        .ttl(null)
        .build();
  }
}
