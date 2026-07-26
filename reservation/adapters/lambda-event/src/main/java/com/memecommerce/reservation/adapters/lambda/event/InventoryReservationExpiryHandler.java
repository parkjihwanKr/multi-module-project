package com.memecommerce.reservation.adapters.lambda.event;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.memecommerce.reservation.port.service.InventoryReservationExpiryServiceV1;
import com.memecommerce.reservation.wiring.InventoryReservationWiring;

public final class InventoryReservationExpiryHandler implements RequestHandler<Object, Void> {
  private final InventoryReservationExpiryServiceV1 service;
  public InventoryReservationExpiryHandler() {
    this(InventoryReservationWiring.expiryService());
  }
  InventoryReservationExpiryHandler(InventoryReservationExpiryServiceV1 service) {
    this.service = service;
  }

  @Override
  public Void handleRequest(Object event, Context context) {
    service.expireHeldReservations();
    return null;
  }
}
