package com.memecommerce.reservation.infra.port;

import com.memecommerce.reservation.domain.entity.InventoryReservation;
import com.memecommerce.reservation.domain.exception.InventoryReservationCustomException;
import com.memecommerce.reservation.domain.exception.InventoryReservationExceptionCode;
import com.memecommerce.reservation.domain.factory.InventoryReservationFactory;
import com.memecommerce.reservation.port.export.InventoryReservationQueryOutboundPortV1;
import com.memecommerce.reservation.port.repository.InventoryReservationAtomicRepositoryV1;
import com.memecommerce.reservation.port.repository.InventoryReservationQueryRepositoryV1;
import com.memecommerce.reservation.port.usecase.query.GetInventoryReservationQuery;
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
  private final InventoryReservationQueryRepositoryV1 inventoryReservationCrudRepository;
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
}
