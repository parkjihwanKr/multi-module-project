package com.memecommerce.reservation.port.repository;

import com.memecommerce.reservation.domain.entity.InventoryReservation;
import java.time.Instant;
import java.util.Optional;

public interface InventoryReservationQueryRepositoryV1 {
  Optional<InventoryReservation> find(String orderId);
  Optional<InventoryReservation> findById(String orderId);
  Instant getTtl(String productId, String orderId);
}
