package com.memecommerce.reservation.infra.service;

import com.memecommerce.reservation.domain.entity.InventoryReservation;
import com.memecommerce.reservation.domain.exception.InventoryReservationCustomException;
import com.memecommerce.reservation.domain.exception.InventoryReservationExceptionCode;
import com.memecommerce.reservation.domain.factory.InventoryReservationFactory;
import com.memecommerce.reservation.port.export.InventoryReservationOutboundPortV1;
import com.memecommerce.reservation.port.repository.InventoryReservationRepositoryV1;
import com.memecommerce.reservation.port.usecase.command.InventoryReservationHoldCommand;
import com.memecommerce.reservation.port.usecase.snapshot.InventoryReservationSnapshot;
import java.time.Duration;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class InventoryReservationOutboundPortImplV1 implements InventoryReservationOutboundPortV1 {
  private final InventoryReservationFactory inventoryReservationFactory;
  private final InventoryReservationRepositoryV1 inventoryReservationRepository;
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
      InventoryReservationHoldCommand command, String prepareMode) {
    switch (prepareMode) {
      case "PREPARE" -> {
        // 신규 재고 예약 생성
        InventoryReservation inventoryReservation
            = inventoryReservationFactory.of(
                command.getCurrentOrderId(), command.getProductId(),
            command.getReserveQty(), command.getTtl(),
            command.getOrderedSub(),command.getIdempotencyKey());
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
            command.getOrderedSub(),command.getIdempotencyKey());
        inventoryReservationRepository.rehold(
            command.getPrevOrderId(), newInventoryReservation);
        return InventoryReservationSnapshot.from(newInventoryReservation);
      }
      default ->
          throw new InventoryReservationCustomException(
              InventoryReservationExceptionCode.NOT_SUPPORTED_MODE);
    }
  }

  @Override
  public InventoryReservationSnapshot release(InventoryReservationHoldCommand command) {
    return null;
  }
}
