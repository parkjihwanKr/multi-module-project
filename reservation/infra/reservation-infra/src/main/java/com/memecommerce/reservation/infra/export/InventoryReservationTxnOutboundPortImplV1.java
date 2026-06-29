package com.memecommerce.reservation.infra.export;

import com.memecommerce.reservation.domain.entity.InventoryReservation;
import com.memecommerce.reservation.domain.exception.InventoryReservationCustomException;
import com.memecommerce.reservation.domain.exception.InventoryReservationExceptionCode;
import com.memecommerce.reservation.domain.factory.InventoryReservationFactory;
import com.memecommerce.reservation.port.export.InventoryReservationTxnOutboundPortV1;
import com.memecommerce.reservation.port.repository.InventoryReservationAtomicRepositoryV1;
import com.memecommerce.reservation.port.repository.InventoryReservationQueryRepositoryV1;
import com.memecommerce.reservation.port.repository.InventoryReservationTxnRepositoryV1;
import com.memecommerce.reservation.port.usecase.command.HoldInventoryReservationCommand;
import com.memecommerce.reservation.port.usecase.snapshot.InventoryReservationSnapshot;
import java.time.Clock;
import java.time.Duration;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class InventoryReservationTxnOutboundPortImplV1
    implements InventoryReservationTxnOutboundPortV1 {

  private final Clock clock;
  private final InventoryReservationFactory inventoryReservationFactory;
  private static final Duration REUSE_MIN_REMAINING = Duration.ofSeconds(30);
  private final InventoryReservationQueryRepositoryV1 inventoryReservationQueryRepository;
  private final InventoryReservationAtomicRepositoryV1 inventoryReservationAtomicRepository;
  private final InventoryReservationTxnRepositoryV1 inventoryReservationTxnRepository;

  @Override
  public InventoryReservationSnapshot hold(
      HoldInventoryReservationCommand command, String prepareMode) {
    switch (prepareMode) {
      case "PREPARE" -> {
        // 신규 재고 예약 생성
        InventoryReservation inventoryReservation = null;
//            = inventoryReservationFactory.of(
//            command.getCurrentOrderId(), command.getProductId(),
//            command.getReserveQty(), command.getTtl(),
//            command.getOrderedSub(),command.getIdempotencyKey(), clock);
        inventoryReservationAtomicRepository.hold(inventoryReservation);
        return InventoryReservationSnapshot.from(inventoryReservation);
      }
      case "REUSE" -> {
        // 기존의 재고 예약을 그대로 사용함으로 돌려줄 것 없음.
        InventoryReservation inventoryReservation
            = inventoryReservationQueryRepository.findById(command.getCurrentOrderId())
            .orElseThrow(
                () -> new InventoryReservationCustomException(
                    InventoryReservationExceptionCode.NOT_FOUND));
        return InventoryReservationSnapshot.from(inventoryReservation);
      }
      case "OVERWRITE" -> {
        InventoryReservation newInventoryReservation = null;
//            = inventoryReservationFactory.of(
//            command.getCurrentOrderId(), command.getProductId(),
//            command.getReserveQty(), command.getTtl(),
//            command.getOrderedSub(),command.getIdempotencyKey(), clock);
        inventoryReservationTxnRepository.rehold(
            command.getPrevOrderId(), newInventoryReservation);
        return InventoryReservationSnapshot.from(newInventoryReservation);
      }
      default ->
          throw new InventoryReservationCustomException(
              InventoryReservationExceptionCode.NOT_SUPPORTED_MODE);
    }
  }
}
