package com.memecommerce.reservation.wiring;

import com.memecommerce.reservation.domain.factory.InventoryReservationFactory;
import com.memecommerce.reservation.infra.factory.InventoryReservationRepositoryFactory;
import com.memecommerce.reservation.infra.service.InventoryReservationOutboundPortImplV1;
import com.memecommerce.reservation.port.export.InventoryReservationOutboundPortV1;
import com.memecommerce.reservation.port.repository.InventoryReservationRepositoryV1;
import java.time.Clock;

public class InventoryReservationWiring {
  private InventoryReservationWiring() {}
  private static volatile InventoryReservationOutboundPortV1 cachedOutboundPort;

  public static InventoryReservationOutboundPortV1 useOutboundPort() {
    InventoryReservationOutboundPortV1 local = cachedOutboundPort;
    if (local != null) return local;

    synchronized (InventoryReservationWiring.class) {
      if (cachedOutboundPort != null) return cachedOutboundPort;

      // 1) product 내부 outbound(=infra) 구현체 생성
      InventoryReservationRepositoryV1 inventoryReservationRepository =
          InventoryReservationRepositoryFactory.fromEnv();
      InventoryReservationFactory inventoryReservationFactory =
          new InventoryReservationFactory(Clock.systemUTC());

      // 2) 조립
      cachedOutboundPort
          = new InventoryReservationOutboundPortImplV1(
              inventoryReservationFactory, inventoryReservationRepository);

      return cachedOutboundPort;
    }
  }

}
