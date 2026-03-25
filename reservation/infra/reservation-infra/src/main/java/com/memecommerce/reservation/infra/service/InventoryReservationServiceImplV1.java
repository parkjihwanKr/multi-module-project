package com.memecommerce.reservation.infra.service;

import com.memecommerce.common.domain.DomainAssert;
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
  private final InventoryReservationRepositoryV1 inventoryReservationRepository;

  @Override
  public ReservationSnapshotView hold(
      String orderId, String productId, long quantity,
      String orderedSub, String idempotencyKey, Duration holdTtl) {
    CreateInventoryReservationSpec spec
        = CreateInventoryReservationSpec.of(
            orderId, productId, quantity, orderedSub, idempotencyKey, holdTtl);
    // 1) 기존 예약 조회
    Optional<InventoryReservation> maybe = inventoryReservationRepository.findById(spec.getOrderId());

    // 2) 없으면 최초 hold
    if (maybe.isEmpty()) {
      InventoryReservation created = null; // inventoryReservationFactory.holdFrom(spec);

      inventoryReservationRepository.putIfAbsent(created);

      return ReservationSnapshotView.of(
          created.getOrderId(),
          created.getProductId(),
          created.getQuantity(),
          created.getStatus().getCode(),
          created.getExpiresAt()
      );
    }

    InventoryReservation existing = maybe.get();

    // 3) HELD 상태 처리
    if (existing.getStatus() == InventoryReservationStatus.HELD) {

      // 만료면 일단 실패(정책 선택지: 만료면 overwrite 허용도 가능)
      if (existing.getExpiresAt() != null && existing.getExpiresAt().isBefore(Instant.now())) {
        throw new InventoryReservationCustomException(
            InventoryReservationExceptionCode.EXPIRED);
      }

      // idemKey 없으면(이상 데이터) -> 정책적으로 막음
      if (existing.getIdempotencyKey() == null) {
        throw new InventoryReservationCustomException(
            InventoryReservationExceptionCode.ALREADY_HELD_DIFFERENT_IDEMPOTENCY_KEY);
      }

      // 같은 idemKey
      if (existing.getIdempotencyKey().equals(spec.getIdempotencyKey())) {

        // spec이 동일하면 => TTL 연장(re-hold)
        if (CreateInventoryReservationSpec.equalsToObject(existing, spec)) {
          InventoryReservation reheld = null;
              // inventoryReservationFactory.reholdFrom(existing, spec);

          // update 조건: ver & idemKey 일치
          inventoryReservationRepository.overwriteHeldByIdem(
              reheld,
              existing.getVer(),
              existing.getIdempotencyKey()
          );

          return ReservationSnapshotView.of(
              reheld.getOrderId(),
              reheld.getProductId(),
              reheld.getQuantity(),
              reheld.getStatus().getCode(),
              reheld.getExpiresAt()
          );
        }

        // 같은 idemKey인데 spec이 달라짐(클라/서버 버그 혹은 공격)
        // - 새 에러코드 추가 없이 기존 코드 재사용 (의미상 "멱등키 동일하지만 요청 내용 불일치" 케이스)
        throw new InventoryReservationCustomException(
            InventoryReservationExceptionCode.ALREADY_HELD_DIFFERENT_IDEMPOTENCY_KEY);
      }

      // 다른 idemKey면 이미 다른 요청으로 hold된 상태
      throw new InventoryReservationCustomException(
          InventoryReservationExceptionCode.ALREADY_HELD_DIFFERENT_IDEMPOTENCY_KEY);
    }

    // 4) HELD가 아니면(= CONSUME/RELEASED 등) 최종 상태로 간주
    throw new InventoryReservationCustomException(
        InventoryReservationExceptionCode.ALREADY_FINALIZED);
  }

  @Override
  public ReservationSnapshotView findByIdHeldStatus(String orderId) {
    InventoryReservation r = inventoryReservationRepository.findById(orderId)
        .orElseThrow(() -> new InventoryReservationCustomException(
            InventoryReservationExceptionCode.NOT_FOUND));

    // HELD 아니면 불가
    if (r.getStatus() != InventoryReservationStatus.HELD) {
      throw new InventoryReservationCustomException(
          InventoryReservationExceptionCode.NOT_HELD_STATUS);
    }

    // 만료면 불가
    if (r.getExpiresAt() != null && r.getExpiresAt().isBefore(Instant.now())) {
      throw new InventoryReservationCustomException(
          InventoryReservationExceptionCode.EXPIRED);
    }

    return ReservationSnapshotView.of(
        r.getOrderId(),
        r.getProductId(),
        r.getQuantity(),
        r.getStatus().getCode(),
        r.getExpiresAt()
    );
  }

  @Override
  public ReservationSnapshotView release(
      String orderId, String productId, long quantity,
      String orderedSub, String idempotencyKey, Duration holdTtl){
    return null;
  }

  @Override
  public ReservationSnapshotView consume(
      String orderId, String productId, long quantity,
      String orderedSub, String idempotencyKey){
    // 1) 파라미터 검증
    InventoryReservation saved = findById(orderId);

    // 2) 저장되어있는 재고 예약에 대한 검증
    if (saved.getStatus().equals(InventoryReservationStatus.CONSUMED)) {
      // 요청 필드가 저장된 값과 다르면 차단 (orderId만 맞춰서 호출하는 케이스 방지)
      if (!DomainAssert.equalsTo(orderId, saved.getOrderId())
          || !DomainAssert.equalsTo(productId, saved.getProductId())
          || !DomainAssert.equalsTo(quantity, saved.getQuantity())
          || !DomainAssert.equalsTo(orderedSub, saved.getOrderedSub())
          || !DomainAssert.equalsTo(idempotencyKey, saved.getIdempotencyKey())) {
        throw new InventoryReservationCustomException(
            InventoryReservationExceptionCode.NOT_MATCH_FIELDS);
      }

      return ReservationSnapshotView.of(
          saved.getOrderId(), saved.getProductId(), saved.getQuantity(),
          saved.getStatus().getCode(), saved.getExpiresAt());
    }

    // 3) CONSUME 상태면 그대로 반환
    InventoryReservation before = validateReturnBefore(
        InventoryReservationStatus.CONSUMED, saved, orderId,
        productId, quantity, orderedSub, idempotencyKey);

    // 4) 완료 상태로 변경
    InventoryReservation updated = null;
        // = inventoryReservationFactory.updateStatus(before);

    // 5) 저장 시도
    inventoryReservationRepository.consume(updated);

    // 6) 조립 및 저장 후, 반환
    return ReservationSnapshotView.of(
        updated.getOrderId(), updated.getProductId(), updated.getQuantity(),
        updated.getStatus().getCode(), updated.getExpiresAt());
  }

  @Override
  public void assertReusableTtl(String productId, String orderId, Duration minRemaining) {
    Instant ttl = inventoryReservationRepository.getTtl(productId, orderId);

    Instant now = Instant.now();
    long leftSec = Duration.between(now, ttl).getSeconds();

    if (leftSec < minRemaining.getSeconds())
      throw new InventoryReservationCustomException(
          InventoryReservationExceptionCode.REUSE_FORBIDDEN_NEAR_EXPIRY);
  }

  private InventoryReservation findById(String orderId){
    return inventoryReservationRepository.findById(orderId).orElseThrow(
        ()-> new InventoryReservationCustomException(InventoryReservationExceptionCode.NOT_FOUND));
  }

  private InventoryReservation validateReturnBefore(
      InventoryReservationStatus wantedStatus, InventoryReservation before,
      String orderId, String productId, Long quantity,
      String orderedSub, String idempotencyKey){
    switch (wantedStatus) {
      case CONSUMED -> {
        if (!DomainAssert.equalsTo(orderId, before.getOrderId())
            || !DomainAssert.equalsTo(productId, before.getProductId())
            || !DomainAssert.equalsTo(quantity, before.getQuantity())
            || !DomainAssert.equalsTo(orderedSub, before.getOrderedSub())
            || !DomainAssert.equalsTo(idempotencyKey, before.getIdempotencyKey())) {
          throw new InventoryReservationCustomException(
              InventoryReservationExceptionCode.NOT_MATCH_FIELDS);
        }

        // HELD만 CONSUME 가능
        if (!before.getStatus().equals(InventoryReservationStatus.HELD))
          throw new InventoryReservationCustomException(
              InventoryReservationExceptionCode.ALREADY_COMPLETED_STATUS);

        // 만료면 불가
        if (before.getExpiresAt() == null || before.getExpiresAt().isBefore(Instant.now()))
          throw new InventoryReservationCustomException(InventoryReservationExceptionCode.EXPIRED);

        return before;
      }

      case HELD, RELEASED -> {
        // 아직 미구현
        throw new InventoryReservationCustomException(
            InventoryReservationExceptionCode.ALREADY_COMPLETED_STATUS);
      }
      default -> throw new InventoryReservationCustomException(
          InventoryReservationExceptionCode.NOT_EXIST_STATUS);
    }
  }
}
