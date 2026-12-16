package com.memecommerce.reservation.adapters.lambda.event;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.memecommerce.reservation.port.service.InventoryReservationExpiryServiceV1;
import com.memecommerce.reservation.wiring.InventoryReservationWiring;
import java.util.Objects;

public final class InventoryReservationExpiryHandler implements RequestHandler<Object, Void> {
  private final InventoryReservationExpiryServiceV1 applicationService;

  public InventoryReservationExpiryHandler() {
    this(InventoryReservationWiring.expiryService());
  }

  InventoryReservationExpiryHandler(InventoryReservationExpiryServiceV1 applicationService) {
    this.applicationService = Objects.requireNonNull(applicationService, "applicationService");
  }

  @Override
  public Void handleRequest(Object event, Context context) {
    applicationService.expireHeldReservations();
    return null;
  }
}
