package com.memecommerce.reservation.infra.service;

import com.memecommerce.reservation.port.service.InventoryReservationExpiryServiceV1;
import java.time.Clock;
import java.time.Instant;
import com.memecommerce.reservation.port.repository.InventoryReservationQueryRepositoryV1;
import com.memecommerce.reservation.port.repository.InventoryReservationTxnRepositoryV1;

/** 만료된 HELD 예약을 EXPIRED로 전이하고 동일 트랜잭션에서 재고를 반환한다. */
public final class InventoryReservationExpiryServiceImplV1
    implements InventoryReservationExpiryServiceV1 {
  private static final int PAGE_SIZE = 25;
  private final InventoryReservationQueryRepositoryV1 queryRepository;
  private final InventoryReservationTxnRepositoryV1 txnRepository;
  private final Clock clock;

  public InventoryReservationExpiryServiceImplV1(
      InventoryReservationQueryRepositoryV1 queryRepository,
      InventoryReservationTxnRepositoryV1 txnRepository, Clock clock) {
    this.queryRepository = queryRepository;
    this.txnRepository = txnRepository;
    this.clock = clock;
  }

  @Override
  public void expireHeldReservations() {
    Instant now = Instant.now(clock);
    queryRepository.findExpiredHeld(now, PAGE_SIZE)
        .forEach(reservation -> txnRepository.expireAndReleaseInventory(reservation, now));
  }
}
