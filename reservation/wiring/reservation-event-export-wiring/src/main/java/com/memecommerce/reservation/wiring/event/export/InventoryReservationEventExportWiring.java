package com.memecommerce.reservation.wiring.event.export;

import com.memecommerce.reservation.infra.event.export.repository.InventoryReservationEventOutboxDdbAdapterV1;
import com.memecommerce.reservation.infra.event.export.service.InventoryReservationEventOutboundPortImplV1;
import com.memecommerce.reservation.port.export.event.service.InventoryReservationEventOutboundPortV1;
import java.time.Clock;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public final class InventoryReservationEventExportWiring {
  private InventoryReservationEventExportWiring(){}

  private static final String RESERVATION_OUTBOX_TABLE =
      Optional.ofNullable(System.getenv("RESERVATION_OUTBOX_TABLE"))
          .or(() -> Optional.ofNullable(System.getenv("RESERVATION_OUTBOX_TABLE_NAME")))
          .orElse("memeowhub-reservations-outbox");
  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static volatile InventoryReservationEventOutboxDdbAdapterV1 cachedOutboxAdapter;
  private static volatile InventoryReservationEventOutboundPortV1 cachedEventOutboundPort;

  public static InventoryReservationEventOutboundPortV1 eventOutboundPort(DynamoDbClient dynamoDbClient) {
    InventoryReservationEventOutboundPortV1 local = cachedEventOutboundPort;
    if (local != null) {
      return local;
    }

    synchronized (InventoryReservationEventExportWiring.class) {
      if (cachedEventOutboundPort == null) {
        cachedEventOutboundPort =
            new InventoryReservationEventOutboundPortImplV1(
                UTC_CLOCK,
                outboxAdapter(dynamoDbClient));
      }
      return cachedEventOutboundPort;
    }
  }

  private static InventoryReservationEventOutboxDdbAdapterV1 outboxAdapter(DynamoDbClient dynamoDbClient) {
    InventoryReservationEventOutboxDdbAdapterV1 local = cachedOutboxAdapter;
    if (local != null) {
      return local;
    }

    synchronized (InventoryReservationEventExportWiring.class) {
      if (cachedOutboxAdapter == null) {
        cachedOutboxAdapter =
            new InventoryReservationEventOutboxDdbAdapterV1(dynamoDbClient, RESERVATION_OUTBOX_TABLE);
      }
      return cachedOutboxAdapter;
    }
  }
}
