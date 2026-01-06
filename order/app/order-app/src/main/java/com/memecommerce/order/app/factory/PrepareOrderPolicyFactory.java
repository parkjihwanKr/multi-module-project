package com.memecommerce.order.app.factory;

import com.memecommerce.order.app.policy.PrepareOrderPolicyImplV1;
import com.memecommerce.order.app.policy.PrepareOrderPolicyV1;
import com.memecommerce.reservation.port.service.InventoryReservationServiceV1;

public final class PrepareOrderPolicyFactory {
  private PrepareOrderPolicyFactory() {}

  public static PrepareOrderPolicyV1 fromEnv(InventoryReservationServiceV1 reservationService) {
    return new PrepareOrderPolicyImplV1(reservationService);
  }
}

