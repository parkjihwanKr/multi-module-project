package com.memecommerce.order.app.policy;

import com.memecommerce.reservation.port.service.InventoryReservationServiceV1;
import java.time.Duration;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class CancelOrderPolicyImplV1 implements CancelOrderPolicyV1{
  private static final Duration REUSE_MIN_REMAINING = Duration.ofSeconds(30);

  private final InventoryReservationServiceV1 inventoryReservationService;

}
