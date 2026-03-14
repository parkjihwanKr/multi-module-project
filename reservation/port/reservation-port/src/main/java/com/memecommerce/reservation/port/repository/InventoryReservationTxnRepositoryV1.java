package com.memecommerce.reservation.port.repository;

import com.memecommerce.reservation.domain.entity.InventoryReservation;

public interface InventoryReservationTxnRepositoryV1 {
  void rehold(String prevId, InventoryReservation inventoryReservation);
}
