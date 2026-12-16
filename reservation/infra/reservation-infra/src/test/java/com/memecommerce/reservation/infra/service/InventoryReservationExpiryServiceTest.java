package com.memecommerce.reservation.infra.service;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.*;

import com.memecommerce.reservation.domain.entity.InventoryReservation;
import com.memecommerce.reservation.port.repository.InventoryReservationQueryRepositoryV1;
import com.memecommerce.reservation.port.repository.InventoryReservationTxnRepositoryV1;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;

class InventoryReservationExpiryServiceTest {
  private static final Instant NOW = Instant.parse("2026-10-10T00:00:00Z");
  private final InventoryReservationQueryRepositoryV1 query = mock(InventoryReservationQueryRepositoryV1.class);
  private final InventoryReservationTxnRepositoryV1 txn = mock(InventoryReservationTxnRepositoryV1.class);

  @Test
  void continuesPastEmptyPagesAndStopsAtPageLimit() {
    var first = reservation("first");
    var second = reservation("second");
    var deferred = reservation("deferred");
    when(query.getExpiredIndependentReservationPages(NOW, 25))
        .thenReturn(List.of(List.of(), List.of(first, second), List.of(deferred)));
    service(Clock.fixed(NOW, ZoneOffset.UTC), 2).expireHeldReservations();
    verify(txn).expireAndReleaseInventory(first, NOW);
    verify(txn).expireAndReleaseInventory(second, NOW);
    verify(txn, never()).expireAndReleaseInventory(deferred, NOW);
  }

  @Test
  void stopsInsidePageWhenTimeBudgetExpires() {
    var first = reservation("first");
    var deferred = reservation("deferred");
    Clock clock = mock(Clock.class);
    when(clock.instant()).thenReturn(NOW, NOW, NOW, NOW.plusSeconds(45));
    when(query.getExpiredIndependentReservationPages(NOW, 25)).thenReturn(List.of(List.of(first, deferred)));
    service(clock, 10).expireHeldReservations();
    verify(txn).expireAndReleaseInventory(first, NOW);
    verify(txn, never()).expireAndReleaseInventory(deferred, NOW);
  }

  @Test
  void propagatesStorageFailureForLambdaRetry() {
    var first = reservation("first");
    when(query.getExpiredIndependentReservationPages(any(), anyInt())).thenReturn(List.of(List.of(first)));
    doThrow(new IllegalStateException("ddb unavailable")).when(txn).expireAndReleaseInventory(first, NOW);
    assertThrows(IllegalStateException.class, () -> service(Clock.fixed(NOW, ZoneOffset.UTC), 10).expireHeldReservations());
  }

  private InventoryReservationExpiryServiceImplV1 service(Clock clock, int maxPages) {
    return new InventoryReservationExpiryServiceImplV1(query, txn, clock, 25, maxPages, Duration.ofSeconds(45));
  }

  private static InventoryReservation reservation(String id) {
    return InventoryReservation.builder().orderId(id).build();
  }
}
