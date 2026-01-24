package com.memecommerce.reservation.port.repository;

import com.memecommerce.reservation.domain.entity.InventoryReservation;
import java.time.Instant;
import java.util.Optional;

public interface InventoryReservationRepositoryV1 {
  Optional<InventoryReservation> findById(String orderId);
  void putIfAbsent(InventoryReservation reservation);
  void overwriteHeldByIdem(
      InventoryReservation reservation, Long expectedVer, String expectedIdempotencyKey);
  void hold(InventoryReservation inventoryReservation);
  void consume(InventoryReservation inventoryReservation);
  Instant getTtl(String productId, String orderId);
  void rehold(String prevId, InventoryReservation inventoryReservation);
}
