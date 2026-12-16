package com.memecommerce.inventory.infra.consumer.event.service;

import com.memecommerce.inventory.infra.consumer.event.repository.*;
import com.memecommerce.inventory.port.consumer.event.usecase.message.InventoryOutboxMessage;
import java.time.*;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class InventoryStockOutboxConsumerTest {
  private final Instant now = Instant.parse("2026-10-02T00:00:00Z");
  private final InventoryOutboxConsumerRepositoryV1 outbox = mock(InventoryOutboxConsumerRepositoryV1.class);
  private final InventoryAtomicRepositoryV1 inventory = mock(InventoryAtomicRepositoryV1.class);
  private final InventoryReservationReleaseInboxRepositoryV1 inbox = mock(InventoryReservationReleaseInboxRepositoryV1.class);
  @SuppressWarnings("unchecked") private final Consumer<String> status = mock(Consumer.class);
  private final InventoryOutboxConsumeProcessorServiceImplV1 service = new InventoryOutboxConsumeProcessorServiceImplV1(
      Clock.fixed(now, ZoneOffset.UTC), outbox, inventory, inbox, status);

  @Test void stockEventSyncsStatusAndCompletesWithoutChangingStockAgain() {
    when(outbox.tryMarkProcessing("stock-event", now, true)).thenReturn(true);
    service.consume(message());
    var order = inOrder(outbox, status); order.verify(outbox).tryMarkProcessing("stock-event", now, true);
    order.verify(status).accept("p#BLACK#M"); order.verify(outbox).markDone("stock-event", now);
    verifyNoInteractions(inventory, inbox);
  }
  @Test void duplicateCompletedEventDoesNotRepeatStatusWork() {
    when(outbox.tryMarkProcessing("stock-event", now, true)).thenReturn(false);
    service.consume(message()); verifyNoInteractions(status, inventory, inbox);
    verify(outbox, never()).markDone(anyString(), any());
  }
  @Test void projectionFailureMarksRetryableFailureThenSuccessfulReplayCompletes() {
    when(outbox.tryMarkProcessing("stock-event", now, true)).thenReturn(true);
    doThrow(new IllegalStateException("projection failure")).doNothing().when(status).accept("p#BLACK#M");
    assertThrows(IllegalStateException.class, () -> service.consume(message()));
    verify(outbox).markFailed("stock-event", "projection failure", now);
    verify(outbox, never()).markDone(anyString(), any());
    service.consume(message()); verify(outbox).markDone("stock-event", now);
    verifyNoInteractions(inventory, inbox);
  }
  private static InventoryOutboxMessage message() {
    return new InventoryOutboxMessage("stock-event", "INVENTORY_STOCK_CHANGED", "PENDING", null,
        "p#BLACK#M", null, null, null, null, null, null, null, null, null);
  }
}
