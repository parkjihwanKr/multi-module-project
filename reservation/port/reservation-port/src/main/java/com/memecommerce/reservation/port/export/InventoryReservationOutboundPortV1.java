package com.memecommerce.reservation.port.export;

import com.memecommerce.reservation.port.usecase.command.InventoryReservationHoldCommand;
import com.memecommerce.reservation.port.usecase.snapshot.InventoryReservationSnapshot;
import java.time.Duration;

public interface InventoryReservationOutboundPortV1 {
  void assertReusableTtl(String productId, String orderId);
  InventoryReservationSnapshot hold(
      InventoryReservationHoldCommand command, String prepareMode);
  InventoryReservationSnapshot release(InventoryReservationHoldCommand command);
}
