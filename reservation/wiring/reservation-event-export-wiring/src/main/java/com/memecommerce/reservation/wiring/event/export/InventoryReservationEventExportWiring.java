package com.memecommerce.reservation.wiring.event.export;

import com.memecommerce.reservation.infra.export.InventoryReservationEventOutboundPortImplV1;
import com.memecommerce.reservation.port.export.event.service.InventoryReservationEventOutboundPortV1;
import com.memecommerce.reservation.wiring.InventoryReservationWiring;
import java.time.Clock;

public final class InventoryReservationEventExportWiring {
  private InventoryReservationEventExportWiring(){}

  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static volatile InventoryReservationEventOutboundPortV1 cachedEventOutboundPort;

  public static InventoryReservationEventOutboundPortV1 eventOutboundPort() {
    InventoryReservationEventOutboundPortV1 local = cachedEventOutboundPort;
    if (local != null) {
      return local;
    }

    synchronized (InventoryReservationEventExportWiring.class) {
      if (cachedEventOutboundPort == null) {
        cachedEventOutboundPort =
            new InventoryReservationEventOutboundPortImplV1(
                UTC_CLOCK,
                InventoryReservationWiring.inventoryReservationOutboxRepository());
      }
      return cachedEventOutboundPort;
    }
  }
}
