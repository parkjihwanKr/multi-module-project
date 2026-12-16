package com.memecommerce.reservation.infra.service;

import com.memecommerce.reservation.port.service.InventoryReservationExpiryServiceV1;
import java.time.Clock;
import java.time.Instant;
import java.time.Duration;
import java.util.Objects;
import com.memecommerce.reservation.port.repository.InventoryReservationQueryRepositoryV1;
import com.memecommerce.reservation.port.repository.InventoryReservationTxnRepositoryV1;

/** 독립 예약을 EXPIRED로 전이하고 같은 트랜잭션에서 재고 반환 Outbox를 저장한다. */
public final class InventoryReservationExpiryServiceImplV1
    implements InventoryReservationExpiryServiceV1 {
  private final InventoryReservationQueryRepositoryV1 queryRepository;
  private final InventoryReservationTxnRepositoryV1 txnRepository;
  private final Clock clock;
  private final int pageSize;
  private final int maxPages;
  private final Duration processingBudget;

  public InventoryReservationExpiryServiceImplV1(
      InventoryReservationQueryRepositoryV1 queryRepository,
      InventoryReservationTxnRepositoryV1 txnRepository, Clock clock) {
    this(queryRepository, txnRepository, clock, 25, 10, Duration.ofSeconds(45));
  }

  public InventoryReservationExpiryServiceImplV1(
      InventoryReservationQueryRepositoryV1 queryRepository,
      InventoryReservationTxnRepositoryV1 txnRepository, Clock clock,
      int pageSize, int maxPages, Duration processingBudget) {
    if (pageSize < 1 || pageSize > 100 || maxPages < 1 || maxPages > 100
        || processingBudget == null || processingBudget.isNegative()
        || processingBudget.isZero() || processingBudget.compareTo(Duration.ofSeconds(45)) > 0) {
      throw new IllegalArgumentException("예약 만료 처리 한도 설정이 올바르지 않습니다.");
    }
    this.queryRepository = Objects.requireNonNull(queryRepository);
    this.txnRepository = Objects.requireNonNull(txnRepository);
    this.clock = Objects.requireNonNull(clock);
    this.pageSize = pageSize;
    this.maxPages = maxPages;
    this.processingBudget = processingBudget;
  }

  @Override
  public void expireHeldReservations() {
    Instant now = Instant.now(clock);
    Instant deadline = now.plus(processingBudget);
    var pages = queryRepository.getExpiredIndependentReservationPages(now, pageSize).iterator();
    // 1) 페이지 수와 시간 한도를 넘기면 다음 1분 실행에서 남은 예약을 처리한다.
    for (int page = 0; page < maxPages && clock.instant().isBefore(deadline); page++) {
      if (!pages.hasNext()) return;
      for (var reservation : pages.next()) {
        if (!clock.instant().isBefore(deadline)) return;
        txnRepository.expireAndReleaseInventory(reservation, now);
      }
    }
  }
}
