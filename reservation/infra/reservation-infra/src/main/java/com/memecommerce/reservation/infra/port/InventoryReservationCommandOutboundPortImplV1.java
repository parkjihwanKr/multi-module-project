package com.memecommerce.reservation.infra.port;

import com.memecommerce.reservation.domain.entity.InventoryReservation;
import com.memecommerce.reservation.domain.entity.InventoryReservationStatus;
import com.memecommerce.reservation.domain.exception.InventoryReservationCustomException;
import com.memecommerce.reservation.domain.exception.InventoryReservationExceptionCode;
import com.memecommerce.reservation.domain.factory.InventoryReservationFactory;
import com.memecommerce.reservation.port.export.InventoryReservationCommandOutboundPortV1;
import com.memecommerce.reservation.port.repository.InventoryReservationAtomicRepositoryV1;
import com.memecommerce.reservation.port.repository.InventoryReservationRepositoryV1;
import com.memecommerce.reservation.port.repository.InventoryReservationTxnRepositoryV1;
import com.memecommerce.reservation.port.usecase.command.ConfirmInventoryReservationCommand;
import com.memecommerce.reservation.port.usecase.command.HoldInventoryReservationCommand;
import com.memecommerce.reservation.port.usecase.snapshot.InventoryReservationSnapshot;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class InventoryReservationCommandOutboundPortImplV1 implements
    InventoryReservationCommandOutboundPortV1 {
  private final Clock clock;
  private final InventoryReservationFactory inventoryReservationFactory;

  private final InventoryReservationRepositoryV1 inventoryReservationRepository;
  private final InventoryReservationTxnRepositoryV1 inventoryReservationTxnRepository;
  private static final Duration REMAINING_MIN_SEC = Duration.ofSeconds(30);
  @Override
  public void assertReusableTtl(String productId, String orderId) {
    Instant ttl = inventoryReservationRepository.getTtl(productId, orderId);

    Instant now = Instant.now();
    long leftSec = Duration.between(now, ttl).getSeconds();

    if (leftSec < REMAINING_MIN_SEC.getSeconds())
      throw new InventoryReservationCustomException(
          InventoryReservationExceptionCode.REUSE_FORBIDDEN_NEAR_EXPIRY);
  }

  @Override
  public InventoryReservationSnapshot hold(
      HoldInventoryReservationCommand command, String prepareMode) {
    switch (prepareMode) {
      case "PREPARE" -> {
        // 신규 재고 예약 생성
        InventoryReservation inventoryReservation
            = inventoryReservationFactory.of(
                command.getCurrentOrderId(), command.getProductId(),
            command.getReserveQty(), command.getTtl(),
            command.getOrderedSub(),command.getIdempotencyKey(), clock);
        inventoryReservationRepository.hold(inventoryReservation);
        return InventoryReservationSnapshot.from(inventoryReservation);
      }
      case "REUSE" -> {
        // 기존의 재고 예약을 그대로 사용함으로 돌려줄 것 없음.
        InventoryReservation inventoryReservation
            = inventoryReservationRepository.findById(command.getCurrentOrderId())
            .orElseThrow(
                () -> new InventoryReservationCustomException(
                    InventoryReservationExceptionCode.NOT_FOUND));
        return InventoryReservationSnapshot.from(inventoryReservation);
      }
      case "OVERWRITE" -> {
        InventoryReservation newInventoryReservation
            = inventoryReservationFactory.of(
            command.getCurrentOrderId(), command.getProductId(),
            command.getReserveQty(), command.getTtl(),
            command.getOrderedSub(),command.getIdempotencyKey(), clock);
        inventoryReservationTxnRepository.rehold(
            command.getPrevOrderId(), newInventoryReservation);
        return InventoryReservationSnapshot.from(newInventoryReservation);
      }
      default ->
          throw new InventoryReservationCustomException(
              InventoryReservationExceptionCode.NOT_SUPPORTED_MODE);
    }
  }

  @Override
  public InventoryReservationSnapshot release(HoldInventoryReservationCommand command) {
    // 1) 재고 상태 확인
    InventoryReservation held = findById(command.getCurrentOrderId());
    if (!held.getStatus().equals(InventoryReservationStatus.HELD))
      throw new InventoryReservationCustomException(
          InventoryReservationExceptionCode.NOT_HELD_STATUS);

    // 2) 재고 락 해제
    InventoryReservation released =
        inventoryReservationRepository.release(
            command.getCurrentOrderId(), command.getIdempotencyKey(), clock, held.getVer());

    // 3) 반환
    return InventoryReservationSnapshot.from(released);
  }

  @Override
  public InventoryReservationSnapshot confirm(ConfirmInventoryReservationCommand command) {
    // 1) 재고 상태 확인
    InventoryReservation original = findById(command.getId());
    if (!original.getStatus().equals(InventoryReservationStatus.HELD))
      throw new InventoryReservationCustomException(
          InventoryReservationExceptionCode.NOT_HELD_STATUS);

    // 2) 재고 확인
    InventoryReservation updated = inventoryReservationRepository.consume(
        original.getOrderId(), original.getIdempotencyKey(), clock, original.getVer());

    // 3) 반환
    return InventoryReservationSnapshot.from(updated);
  }

  private InventoryReservation findById(String orderId){
    return inventoryReservationRepository.findById(orderId).orElseThrow(
        ()-> new InventoryReservationCustomException(InventoryReservationExceptionCode.NOT_FOUND));
  }
}
