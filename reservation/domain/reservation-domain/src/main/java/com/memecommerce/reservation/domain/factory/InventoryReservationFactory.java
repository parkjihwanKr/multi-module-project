package com.memecommerce.reservation.domain.factory;

import com.memecommerce.reservation.domain.converter.CreateInventoryReservationSpec;
import com.memecommerce.reservation.domain.entity.InventoryReservation;
import com.memecommerce.reservation.domain.entity.InventoryReservationStatus;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

public final class InventoryReservationFactory {
  public InventoryReservationFactory(Clock clock) {
    this.clock = Objects.requireNonNull(clock);
  }
  private final Clock clock;

  public InventoryReservation holdFrom(CreateInventoryReservationSpec spec) {
    Instant now = Instant.now(clock);
    Duration ttl = Duration.ofMinutes(10);
    Instant expiresAt = now.plus(ttl);

    return InventoryReservation.Builder.builder()
        .orderId(spec.getOrderId())
        .productId(spec.getProductId())
        .quantity(spec.getQuantity())
        .orderedSub(spec.getOrderedSub())
        .idempotencyKey(spec.getIdempotencyKey())
        .status(InventoryReservationStatus.HELD)
        .createdAt(now)
        .expiresAt(expiresAt)
        .ttl(ttl.toSeconds())
        .build();
  }
}
