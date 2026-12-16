package com.memecommerce.reservation.port.repository;

import com.memecommerce.reservation.domain.entity.InventoryReservation;
import java.time.Instant;

public interface InventoryReservationTxnRepositoryV1 {
  void rehold(String prevId, InventoryReservation inventoryReservation);
  boolean expireAndReleaseInventory(InventoryReservation reservation, Instant now);
}
