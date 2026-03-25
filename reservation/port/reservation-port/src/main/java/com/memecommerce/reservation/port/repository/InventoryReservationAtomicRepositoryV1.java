package com.memecommerce.reservation.port.repository;

import com.memecommerce.reservation.domain.entity.InventoryReservation;

public interface InventoryReservationAtomicRepositoryV1 {
  InventoryReservation release(
      InventoryReservation updated, String expectedIdempotencyKey);
  void hold(InventoryReservation reservation);
  void putIfAbsent(InventoryReservation reservation);
  InventoryReservation update(InventoryReservation reservation);
  void overwriteHeldByIdem(
      InventoryReservation reservation, Long expectedVer, String expectedIdempotencyKey);
  InventoryReservation consume(InventoryReservation partial);
}
