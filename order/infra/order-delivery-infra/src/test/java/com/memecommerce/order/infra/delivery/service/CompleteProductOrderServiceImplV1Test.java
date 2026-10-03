package com.memecommerce.order.infra.delivery.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.infra.delivery.client.FakeSweetTrackerDeliveryTrackingAdapterV1;
import com.memecommerce.order.infra.delivery.repository.CompleteProductOrderDdbAdapterV1;
import com.memecommerce.order.infra.delivery.validator.CompleteProductOrderValidator;
import com.memecommerce.order.port.delivery.usecase.command.CompleteProductOrderCommand;
import com.memecommerce.order.port.delivery.usecase.result.CompleteProductOrderResult;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class CompleteProductOrderServiceImplV1Test {
  private static final Instant NOW = Instant.parse("2026-09-23T00:00:00Z");

  @Test
  void complete_usesFakeSweetTrackerDeliveredResponse_beforePersistingCompletion() {
    RecordingAdapter adapter = new RecordingAdapter();
    var fake = new FakeSweetTrackerDeliveryTrackingAdapterV1().delivered("04", "123456789012");
    var service =
        new CompleteProductOrderServiceImplV1(Clock.fixed(NOW, ZoneOffset.UTC), adapter, fake);

    var result = service.complete(command());

    assertTrue(adapter.called);
    assertEquals("COMPLETED", result.status());
  }

  @Test
  void complete_rejectsFakeSweetTrackerInTransitResponse_withoutPersistingCompletion() {
    RecordingAdapter adapter = new RecordingAdapter();
    var fake = new FakeSweetTrackerDeliveryTrackingAdapterV1().inTransit("04", "123456789012");
    var service =
        new CompleteProductOrderServiceImplV1(Clock.fixed(NOW, ZoneOffset.UTC), adapter, fake);

    assertThrows(OrderCustomException.class, () -> service.complete(command()));
    assertFalse(adapter.called);
  }

  private static CompleteProductOrderCommand command() {
    return CompleteProductOrderCommand.of(
        "order-1", "delivery-completed-1", "04", "123456789012", "sweet-evt-0001", NOW);
  }

  private static final class RecordingAdapter extends CompleteProductOrderDdbAdapterV1 {
    private boolean called;

    private RecordingAdapter() {
      super(null, "orders", "orders-outbox", new CompleteProductOrderValidator());
    }

    @Override
    public CompleteProductOrderResult complete(
        CompleteProductOrderCommand command, Instant completedAt) {
      called = true;
      return new CompleteProductOrderResult(command.getOrderId(), "COMPLETED");
    }
  }
}
