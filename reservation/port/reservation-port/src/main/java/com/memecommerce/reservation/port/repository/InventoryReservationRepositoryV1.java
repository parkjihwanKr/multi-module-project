package com.memecommerce.reservation.port.repository;

import com.memecommerce.reservation.domain.entity.InventoryReservation;
import java.util.Optional;

public interface InventoryReservationRepositoryV1 {
  Optional<InventoryReservation> findById(String reservationId);
  void hold(InventoryReservation inventoryReservation);
}
