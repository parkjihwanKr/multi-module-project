package com.memecommerce.reservation.domain.factory;

import com.memecommerce.reservation.domain.converter.CreateInventoryReservationSpec;
import com.memecommerce.reservation.domain.entity.InventoryReservation;
import com.memecommerce.reservation.domain.entity.InventoryReservationStatus;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

public final class InventoryReservationFactory {

  public InventoryReservation hold(
      String orderId,
      String productId,
      Long quantity,
      Duration ttl,
      String orderedSub,
      String idempotencyKey,
      Clock clock) {

    Instant now = Instant.now(clock);
    Instant expiresAt = now.plus(ttl);
    long ttlToLong = expiresAt.getEpochSecond();

    return InventoryReservation.Builder.builder()
        .orderId(orderId)
        .productId(productId)
        .quantity(quantity)
        .status(InventoryReservationStatus.HELD)
        .createdAt(now)
        .updatedAt(now)
        .expiresAt(expiresAt)
        .ttl(ttlToLong)
        .orderedSub(orderedSub)
        .idempotencyKey(idempotencyKey)
        .ver(null)
        .build();
  }

  public InventoryReservation holdFrom(CreateInventoryReservationSpec spec, Clock clock) {
    Instant now = Instant.now(clock);
    Instant expiresAt = now.plus(spec.getHoldTtl());
    long ttl = expiresAt.getEpochSecond();

    return InventoryReservation.Builder.builder()
        .orderId(spec.getOrderId())
        .productId(spec.getProductId())
        .quantity(spec.getQuantity())
        .status(InventoryReservationStatus.HELD)
        .createdAt(now)
        .updatedAt(now)
        .expiresAt(expiresAt)
        .ttl(ttl)
        .orderedSub(spec.getOrderedSub())
        .idempotencyKey(spec.getIdempotencyKey())
        .ver(null)
        .build();
  }

  public InventoryReservation reholdFrom(
      InventoryReservation existing,
      CreateInventoryReservationSpec spec,
      Clock clock) {

    Instant now = Instant.now(clock);
    Instant expiresAt = now.plus(spec.getHoldTtl());
    long ttl = expiresAt.getEpochSecond();

    return InventoryReservation.Builder.builder()
        .orderId(existing.getOrderId())
        .productId(existing.getProductId())
        .quantity(existing.getQuantity())
        .status(InventoryReservationStatus.HELD)
        .createdAt(existing.getCreatedAt())
        .updatedAt(now)
        .expiresAt(expiresAt)
        .ttl(ttl)
        .orderedSub(existing.getOrderedSub())
        .idempotencyKey(existing.getIdempotencyKey())
        .ver(existing.getVer())
        .build();
  }

  public InventoryReservation consume(InventoryReservation current, Clock clock) {
    Instant now = Instant.now(clock);

    return current.toBuilder()
        .status(InventoryReservationStatus.CONSUMED)
        .updatedAt(now)
        .expiresAt(now)
        .ttl(0L)
        .build();
  }

  public InventoryReservation release(
      InventoryReservation current, String idempotencyKey, Clock clock) {

    Instant now = Instant.now(clock);

    return current.toBuilder()
        .status(InventoryReservationStatus.RELEASED)
        .updatedAt(now)
        .releasedAt(now)
        .idempotencyKey(idempotencyKey)
        .ttl(0L)
        .build();
  }
}