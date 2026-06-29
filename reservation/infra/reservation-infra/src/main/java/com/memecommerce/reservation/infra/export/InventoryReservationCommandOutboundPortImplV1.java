package com.memecommerce.reservation.infra.export;

import com.memecommerce.reservation.domain.entity.InventoryReservation;
import com.memecommerce.reservation.domain.entity.InventoryReservationStatus;
import com.memecommerce.reservation.domain.exception.InventoryReservationCustomException;
import com.memecommerce.reservation.domain.exception.InventoryReservationExceptionCode;
import com.memecommerce.reservation.domain.factory.InventoryReservationFactory;
import com.memecommerce.reservation.port.export.InventoryReservationCommandOutboundPortV1;
import com.memecommerce.reservation.port.repository.InventoryReservationAtomicRepositoryV1;
import com.memecommerce.reservation.port.repository.InventoryReservationQueryRepositoryV1;
import com.memecommerce.reservation.port.repository.InventoryReservationTxnRepositoryV1;
import com.memecommerce.reservation.port.usecase.command.ConfirmInventoryReservationCommand;
import com.memecommerce.reservation.port.usecase.command.HoldInventoryReservationCommand;
import com.memecommerce.reservation.port.usecase.snapshot.InventoryReservationSnapshot;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class InventoryReservationCommandOutboundPortImplV1
    implements InventoryReservationCommandOutboundPortV1 {

  private static final Duration REMAINING_MIN_SEC = Duration.ofSeconds(30);

  private final Clock clock;
  private final InventoryReservationFactory inventoryReservationFactory;
  private final InventoryReservationQueryRepositoryV1 inventoryReservationQueryRepository;
  private final InventoryReservationAtomicRepositoryV1 inventoryReservationAtomicRepository;
  private final InventoryReservationTxnRepositoryV1 inventoryReservationTxnRepository;

  @Override
  public void assertReusableTtl(String productId, String orderId) {
    Instant ttl = inventoryReservationQueryRepository.getTtl(productId, orderId);
    if (ttl == null) {
      throw new InventoryReservationCustomException(
          InventoryReservationExceptionCode.NOT_FOUND);
    }

    Instant now = Instant.now(clock);
    long leftSec = Duration.between(now, ttl).getSeconds();

    if (leftSec < REMAINING_MIN_SEC.getSeconds()) {
      throw new InventoryReservationCustomException(
          InventoryReservationExceptionCode.REUSE_FORBIDDEN_NEAR_EXPIRY);
    }
  }

  @Override
  public InventoryReservationSnapshot hold(
      HoldInventoryReservationCommand command, String prepareMode) {

    switch (prepareMode) {
      case "PREPARE" -> {
        InventoryReservation inventoryReservation =
            inventoryReservationFactory.hold(
                command.getCurrentOrderId(),
                command.getProductId(),
                command.getReserveQty(),
                command.getTtl(),
                command.getOrderedSub(),
                command.getIdempotencyKey(),
                clock);

        inventoryReservationAtomicRepository.hold(inventoryReservation);
        return InventoryReservationSnapshot.from(inventoryReservation);
      }
      case "REUSE" -> {
        InventoryReservation inventoryReservation = findById(command.getCurrentOrderId());
        return InventoryReservationSnapshot.from(inventoryReservation);
      }
      case "OVERWRITE" -> {
        InventoryReservation newInventoryReservation =
            inventoryReservationFactory.hold(
                command.getCurrentOrderId(),
                command.getProductId(),
                command.getReserveQty(),
                command.getTtl(),
                command.getOrderedSub(),
                command.getIdempotencyKey(),
                clock);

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
    InventoryReservation held = findById(command.getCurrentOrderId());

    if (!InventoryReservationStatus.HELD.equals(held.getStatus())) {
      throw new InventoryReservationCustomException(
          InventoryReservationExceptionCode.NOT_HELD_STATUS);
    }

    InventoryReservation released =
        inventoryReservationFactory.release(held, command.getIdempotencyKey(), clock);

    InventoryReservation saved =
        inventoryReservationAtomicRepository.release(
            released, command.getIdempotencyKey());

    return InventoryReservationSnapshot.from(saved);
  }

  @Override
  public InventoryReservationSnapshot confirm(ConfirmInventoryReservationCommand command) {
    InventoryReservation original = findById(command.getId());

    if (!InventoryReservationStatus.HELD.equals(original.getStatus())) {
      throw new InventoryReservationCustomException(
          InventoryReservationExceptionCode.NOT_HELD_STATUS);
    }

    InventoryReservation consumed =
        inventoryReservationFactory.consume(original, clock);

    InventoryReservation saved =
        inventoryReservationAtomicRepository.consume(consumed);

    return InventoryReservationSnapshot.from(saved);
  }

  private InventoryReservation findById(String orderId) {
    return inventoryReservationQueryRepository.findById(orderId)
        .orElseThrow(
            () ->
                new InventoryReservationCustomException(
                    InventoryReservationExceptionCode.NOT_FOUND));
  }
}