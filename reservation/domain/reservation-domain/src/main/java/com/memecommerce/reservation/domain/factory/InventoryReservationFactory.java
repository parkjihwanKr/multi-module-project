package com.memecommerce.reservation.domain.factory;

import com.memecommerce.reservation.domain.converter.CreateInventoryReservationSpec;
import com.memecommerce.reservation.domain.entity.InventoryReservation;
import com.memecommerce.reservation.domain.entity.InventoryReservationStatus;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

public final class InventoryReservationFactory {

  public InventoryReservation of(
      String orderId, String productId, Long quantity,
      Duration ttl, String orderedSub, String idempotencyKey, Clock clock) {
    Instant now = Instant.now(clock);
    Instant expiresAt = now.plus(ttl);
    long ttlToLong = expiresAt.getEpochSecond();

    return InventoryReservation.Builder.builder()
        .orderId(orderId)
        .productId(productId)
        .quantity(quantity)
        .status(InventoryReservationStatus.HELD)
        .createdAt(now)
        .expiresAt(expiresAt)
        .ttl(ttlToLong)
        .orderedSub(orderedSub)
        .idempotencyKey(idempotencyKey)
        // ver: 최초는 null(Enhanced가 자동으로 1 세팅 or 저장 시 생성) 가정
        .ver(null)
        .build();
  }

  public InventoryReservation holdFrom(CreateInventoryReservationSpec spec) {
    Instant now = null; // Instant.now(clock);
    Instant expiresAt = now.plus(spec.getHoldTtl());
    long ttl = expiresAt.getEpochSecond();

    return InventoryReservation.Builder.builder()
        .orderId(spec.getOrderId())
        .productId(spec.getProductId())
        .quantity(spec.getQuantity())
        .status(InventoryReservationStatus.HELD)
        .createdAt(now)
        .expiresAt(expiresAt)
        .ttl(ttl)
        .orderedSub(spec.getOrderedSub())
        .idempotencyKey(spec.getIdempotencyKey())
        // ver: 최초는 null(Enhanced가 자동으로 1 세팅 or 저장 시 생성) 가정
        .ver(null)
        .build();
  }

  /**
   * re-hold(멱등 재호출)용
   * - 기존 예약을 기반으로 expiresAt/ttl만 연장
   * - 기타 필드는 기존 값 유지(= 완전 멱등에 가깝게)
   *
   * 주의: optimistic lock을 위해 expectedVer를 그대로 item에 실어 update 호출
   */
  public InventoryReservation reholdFrom(
      InventoryReservation existing, CreateInventoryReservationSpec spec) {
    Instant now = null; // Instant.now(clock);

    Instant expiresAt = now.plus(spec.getHoldTtl());
    long ttl = expiresAt.getEpochSecond();

    return InventoryReservation.Builder.builder()
        .orderId(existing.getOrderId())
        .productId(existing.getProductId())
        .quantity(existing.getQuantity())
        .status(InventoryReservationStatus.HELD)
        .createdAt(existing.getCreatedAt())
        .expiresAt(expiresAt)
        .ttl(ttl)
        .orderedSub(existing.getOrderedSub())
        .idempotencyKey(existing.getIdempotencyKey())
        .ver(existing.getVer())
        .build();
  }
  
  public InventoryReservation updateStatus(InventoryReservation current){
    Instant now = null; // Instant.now(clock);
    
    return current.toBuilder()
        // ver 유심히 확인
        // .ver(current.getVer())
        .expiresAt(now)
        .status(InventoryReservationStatus.CONSUMED)
        .build();
  }

  public InventoryReservation of(
      InventoryReservation current, String idempotencyKey, Clock clock) {
    return current.toBuilder()
        .status(InventoryReservationStatus.RELEASED)
        .releasedAt(Instant.now(clock))
        .idempotencyKey(idempotencyKey)
        .ttl(0L)
        .build();
  }
}
