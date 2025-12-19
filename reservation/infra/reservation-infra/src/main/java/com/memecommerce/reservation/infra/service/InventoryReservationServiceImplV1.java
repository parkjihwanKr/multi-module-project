package com.memecommerce.reservation.infra.service;

import com.memecommerce.reservation.domain.converter.CreateInventoryReservationSpec;
import com.memecommerce.reservation.domain.entity.InventoryReservation;
import com.memecommerce.reservation.domain.entity.InventoryReservationStatus;
import com.memecommerce.reservation.domain.exception.InventoryReservationCustomException;
import com.memecommerce.reservation.domain.exception.InventoryReservationExceptionCode;
import com.memecommerce.reservation.domain.factory.InventoryReservationFactory;
import com.memecommerce.reservation.port.repository.InventoryReservationRepositoryV1;
import com.memecommerce.reservation.port.service.InventoryReservationServiceV1;
import com.memecommerce.reservation.port.view.ReservationSnapshotView;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class InventoryReservationServiceImplV1 implements InventoryReservationServiceV1 {
  private final InventoryReservationFactory inventoryReservationFactory;
  private final InventoryReservationRepositoryV1 reservationRepository;

  @Override
  public ReservationSnapshotView hold(
      String orderId, String productId, long quantity,
      String orderedSub, String idempotencyKey, Duration holdTtl) {

    // 1) spec 생성
    CreateInventoryReservationSpec spec = CreateInventoryReservationSpec.of(
        orderId, productId, quantity, orderedSub, idempotencyKey, holdTtl);
    // 2) 재고 예약 존재하는지 확인
    Optional<InventoryReservation> existingOpt
        = reservationRepository.findById(spec.getOrderId());

    // 3) 재고 예약 검증
    if (existingOpt.isPresent()) {
      InventoryReservation existing = existingOpt.get();

      if (existing.getStatus() != null
          && InventoryReservationStatus.HELD.getCode().equals("HELD")) {
        if (existing.getIdempotencyKey() != null
            && existing.getIdempotencyKey().equals(spec.getIdempotencyKey())) {
          return ReservationSnapshotView.of(
              existing.getOrderId(),
              existing.getProductId(), existing.getQuantity(),
              existing.getStatus().getCode(), existing.getExpiresAt());
        }
        throw new InventoryReservationCustomException(
            InventoryReservationExceptionCode.ALREADY_HELD_DIFFERENT_IDEMPOTENCY_KEY);
      }

      throw new InventoryReservationCustomException(
          InventoryReservationExceptionCode.ALREADY_FINALIZED);
    }

    // 4) InventoryReservation 조립
    InventoryReservation inventoryReservation = inventoryReservationFactory.holdFrom(spec);

    // 5) repo는 put 시도만. 실패하면 예외만 던짐(여기서 해석 안 함)
    reservationRepository.hold(inventoryReservation);

    return ReservationSnapshotView.of(
        inventoryReservation.getOrderId(),
        inventoryReservation.getProductId(), inventoryReservation.getQuantity(),
        inventoryReservation.getStatus().getCode(), inventoryReservation.getExpiresAt());
  }

  @Override
  public ReservationSnapshotView findByOrderIdHeldStatus(String orderId) {
    InventoryReservation r = reservationRepository.findById(orderId)
        .orElseThrow(() -> new InventoryReservationCustomException(
            InventoryReservationExceptionCode.NOT_FOUND));

    // 이미 CONFIRMED/RELEASED 등 최종 상태면 진행 불가
    if (!r.getStatus().equals(InventoryReservationStatus.HELD))
      throw new InventoryReservationCustomException(
          InventoryReservationExceptionCode.NOT_HELD_STATUS);

    if (r.getExpiresAt() != null && r.getExpiresAt().isBefore(Instant.now()))
      throw new InventoryReservationCustomException(
          InventoryReservationExceptionCode.EXPIRED);

    return ReservationSnapshotView.of(
        r.getOrderId(), r.getProductId(),
        r.getQuantity(), r.getStatus().getCode(), r.getExpiresAt());
  }
}
