package com.memecommerce.reservation.port.service;

import com.memecommerce.reservation.port.view.ReservationSnapshotView;
import java.time.Duration;

public interface InventoryReservationServiceV1 {
  ReservationSnapshotView hold(
      String orderId, String productId, long quantity,
      String orderedSub, String idempotencyKey, Duration holdTtl);
  ReservationSnapshotView findByIdHeldStatus(String orderId);
  // ReservationSnapshotView findByOrderIdHeldStatus(String orderId);
}
