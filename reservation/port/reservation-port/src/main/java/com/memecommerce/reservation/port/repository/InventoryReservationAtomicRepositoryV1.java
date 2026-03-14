package com.memecommerce.reservation.port.repository;

import com.memecommerce.reservation.domain.entity.InventoryReservation;

public interface InventoryReservationAtomicRepositoryV1 {
  InventoryReservation release(
      InventoryReservation updated, String expectedIdempotencyKey);
}
