package com.memecommerce.reservation.infra.factory;


import com.memecommerce.reservation.domain.factory.InventoryReservationFactory;
import com.memecommerce.reservation.infra.service.InventoryReservationServiceImplV1;
import com.memecommerce.reservation.port.repository.InventoryReservationRepositoryV1;
import com.memecommerce.reservation.port.service.InventoryReservationServiceV1;
import java.time.Clock;
import java.util.Optional;

public final class InventoryReservationServiceFactory {
  private InventoryReservationServiceFactory() {}
  private static volatile InventoryReservationServiceV1 SINGLETON;

  public static InventoryReservationServiceV1 fromEnv() {
    if (SINGLETON == null) {
      synchronized (InventoryReservationServiceFactory.class) {
        if (SINGLETON == null) {
          SINGLETON = build(Clock.systemUTC());
        }
      }
    }
    return SINGLETON;
  }

  public static InventoryReservationFactory fromFactory(Clock clock){
    return new InventoryReservationFactory(clock);
  }

  private static InventoryReservationServiceV1 build(Clock clock) {

    InventoryReservationFactory factory = new InventoryReservationFactory(clock);
    InventoryReservationRepositoryV1 repo
        = InventoryReservationRepositoryFactory.fromEnv();

    return new InventoryReservationServiceImplV1(factory, repo);
  }
}
