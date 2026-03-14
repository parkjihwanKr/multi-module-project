package com.memecommerce.reservation.infra.port;

import com.memecommerce.reservation.domain.entity.InventoryReservation;
import com.memecommerce.reservation.domain.entity.InventoryReservationStatus;
import com.memecommerce.reservation.domain.exception.InventoryReservationCustomException;
import com.memecommerce.reservation.domain.exception.InventoryReservationExceptionCode;
import com.memecommerce.reservation.domain.factory.InventoryReservationFactory;
import com.memecommerce.reservation.port.export.InventoryReservationQueryOutboundPortV1;
import com.memecommerce.reservation.port.repository.InventoryReservationAtomicRepositoryV1;
import com.memecommerce.reservation.port.repository.InventoryReservationCrudRepositoryV1;
import com.memecommerce.reservation.port.usecase.query.GetInventoryReservationQuery;
import com.memecommerce.reservation.port.usecase.query.ReleaseInventoryReservationQuery;
import com.memecommerce.reservation.port.usecase.snapshot.InventoryReservationSnapshot;
import java.time.Clock;
import java.time.Duration;
import java.util.OptionalLong;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class InventoryReservationQueryOutboundPortImplV1 implements
    InventoryReservationQueryOutboundPortV1 {

  private final Clock clock;
  private final InventoryReservationFactory inventoryReservationFactory;
  private static final Duration REUSE_MIN_REMAINING = Duration.ofSeconds(30);
  private final InventoryReservationCrudRepositoryV1 inventoryReservationCrudRepository;
  private final InventoryReservationAtomicRepositoryV1 inventoryReservationAtomicRepository;

  @Override
  public OptionalLong findHeldQty(String orderId) {
    return null;
  }

  @Override
  public InventoryReservationSnapshot find(GetInventoryReservationQuery query) {
    // 1) 재고 예약 조회
    InventoryReservation inventoryReservation
        = inventoryReservationCrudRepository.find(query.getId()).orElseThrow(
        ()-> new InventoryReservationCustomException(InventoryReservationExceptionCode.NOT_FOUND));

    // 2) 재고 예약이 남은 시간이 30초 미만인지?
    if (REUSE_MIN_REMAINING.toSeconds() >= inventoryReservation.getTtl())
      throw new InventoryReservationCustomException(
          InventoryReservationExceptionCode.REUSE_FORBIDDEN_NEAR_EXPIRY);

    // 3) 예약된 수량과 주문 DB에서 저장된 수량이 맞는지?
    if (!query.getReservedQty().equals(inventoryReservation.getQuantity()))
      throw new InventoryReservationCustomException(
          InventoryReservationExceptionCode.RESERVED_QTY_IS_NOT_EQUAL);

    // 4) 모든 검증을 완료한 스냅샷 반환
    return InventoryReservationSnapshot.from(inventoryReservation);
  }

  @Override
  public InventoryReservationSnapshot release(ReleaseInventoryReservationQuery query) {
    // 1) 먼저 조회
    InventoryReservation current
        = inventoryReservationCrudRepository.find(query.getOrderId())
        .orElseThrow(()->
            new InventoryReservationCustomException(InventoryReservationExceptionCode.NOT_FOUND));

    // 2) 정책 분기(비즈니스 로직): 여기서 처리
    String status = current.getStatus().getCode();

    // 2-1) 멱등 성공
    if (InventoryReservationStatus.RELEASED.getCode().equals(status)
        || InventoryReservationStatus.EXPIRED.getCode().equals(status)) {
      return InventoryReservationSnapshot.from(current);
    }

    // 2-2) 결제 확정 상태면 금지(정책)
    if (InventoryReservationStatus.CONSUMED.getCode().equals(status)) {
      throw new InventoryReservationCustomException(
          InventoryReservationExceptionCode.ALREADY_COMPLETED_STATUS);
    }

    // 2-3) reservation 생성 당시 idempotencyKey와 일치해야 release 허용
    if (current.getIdempotencyKey() != null
        && !query.getIdempotencyKey().equals(current.getIdempotencyKey())) {
      throw new InventoryReservationCustomException(
          InventoryReservationExceptionCode.IDEMPOTENCY_MISMATCH);
    }

    // 3) 업데이트 객체 생성
    InventoryReservation updated
        = inventoryReservationFactory.of(
            current, query.getIdempotencyKey(), clock);

    // 4) 저장은 부분 Patch가 필요함으로, CRUD가 아닌 AtomicRepository 사용
    inventoryReservationAtomicRepository.release(updated, query.getIdempotencyKey());

    return InventoryReservationSnapshot.from(updated);
  }
}
