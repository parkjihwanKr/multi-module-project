package com.memecommerce.reservation.infra.service;

import com.memecommerce.reservation.port.export.InventoryReservationQueryOutboundPortV1;
import java.util.OptionalLong;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class InventoryReservationQueryOutboundPortImplV1 implements
    InventoryReservationQueryOutboundPortV1 {

  @Override
  public OptionalLong findHeldQty(String orderId) {
    return null;
  }
}
