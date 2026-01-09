package com.memecommerce.reservation.port.service;

import com.memecommerce.reservation.port.view.ReservationSnapshotView;
import java.time.Duration;
import java.time.Instant;

public interface InventoryReservationServiceV1 {
  /**
   * 재고 락
   * */
  ReservationSnapshotView hold(
      String orderId, String productId, long quantity,
      String orderedSub, String idempotencyKey, Duration holdTtl);
  /**
   * 재고 취소/만료
   * */
  ReservationSnapshotView release(
      String orderId, String productId, long quantity,
      String orderedSub, String idempotencyKey, Duration holdTtl);
  /**
   * 주문 확정
   * */
  ReservationSnapshotView consume(
      String orderId, String productId, long quantity,
      String orderedSub, String idempotencyKey);
  ReservationSnapshotView findByIdHeldStatus(String orderId);
  // ReservationSnapshotView findByOrderIdHeldStatus(String orderId);

  void assertReusableTtl(String productId, String orderId, Duration minRemaining);
}
