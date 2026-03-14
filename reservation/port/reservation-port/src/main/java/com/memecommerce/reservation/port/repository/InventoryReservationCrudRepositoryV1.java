package com.memecommerce.reservation.port.repository;

import com.memecommerce.reservation.domain.entity.InventoryReservation;
import java.time.Instant;
import java.util.Optional;

public interface InventoryReservationCrudRepositoryV1 {
  /**
   * 파티션 키로 재고 예약 조회
   * @param orderId : partitionKey
   * */
  Optional<InventoryReservation> find(String orderId);
  InventoryReservation update(InventoryReservation reservation);
  Optional<InventoryReservation> findById(String orderId);
  void putIfAbsent(InventoryReservation reservation);
  void overwriteHeldByIdem(
      InventoryReservation reservation, Long expectedVer, String expectedIdempotencyKey);
  void hold(InventoryReservation inventoryReservation);
  void consume(InventoryReservation partial);
  Instant getTtl(String productId, String orderId);
}
