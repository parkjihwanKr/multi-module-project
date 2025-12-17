package com.memecommerce.platform.adapters.lambda.reservation;

import com.memecommerce.reservation.infra.factory.InventoryReservationServiceFactory;
import com.memecommerce.reservation.port.service.InventoryReservationServiceV1;

public final class ReservationPorts {
  private static final InventoryReservationServiceV1 INVENTORY_RESERVATION_SERVICE = create();
  private ReservationPorts(){}
  private static InventoryReservationServiceV1 create() {
    // 여기서만 infra 의존
    return InventoryReservationServiceFactory.fromEnv();
  }

  public static InventoryReservationServiceV1 inventoryReservationService() {
    return INVENTORY_RESERVATION_SERVICE;
  }
}
