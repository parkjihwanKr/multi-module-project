package com.memecommerce.reservation.port.export.usecase.snapshot;

import com.memecommerce.reservation.domain.entity.InventoryReservation;
import com.memecommerce.reservation.domain.entity.InventoryReservationStatus;
import java.time.Instant;
import lombok.Builder;
import lombok.Getter;

@Getter
public class ReservationSnapshot {

  private final String orderId;
  private final String productId;
  private final Long quantity;
  private final InventoryReservationStatus status;
  private final Instant expiresAt;
  private final Long ver;
  private final String orderedSub;
  private final String idempotencyKey;

  @Builder
  private ReservationSnapshot(
      String orderId,
      String productId,
      Long quantity,
      InventoryReservationStatus status,
      Instant expiresAt,
      Long ver,
      String orderedSub,
      String idempotencyKey) {
    this.orderId = orderId;
    this.productId = productId;
    this.quantity = quantity;
    this.status = status;
    this.expiresAt = expiresAt;
    this.ver = ver;
    this.orderedSub = orderedSub;
    this.idempotencyKey = idempotencyKey;
  }

  public static ReservationSnapshot from(InventoryReservation reservation) {
    return ReservationSnapshot.builder()
        .orderId(reservation.getOrderId())
        .productId(reservation.getProductId())
        .quantity(reservation.getQuantity())
        .status(reservation.getStatus())
        .expiresAt(reservation.getExpiresAt())
        .ver(reservation.getVer())
        .orderedSub(reservation.getOrderedSub())
        .idempotencyKey(reservation.getIdempotencyKey())
        .build();
  }
}
