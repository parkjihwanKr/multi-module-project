package com.memecommerce.reservation.port.export;

import com.memecommerce.reservation.port.usecase.command.ConfirmInventoryReservationCommand;
import com.memecommerce.reservation.port.usecase.command.HoldInventoryReservationCommand;
import com.memecommerce.reservation.port.usecase.snapshot.InventoryReservationSnapshot;

public interface InventoryReservationCommandOutboundPortV1 {
  void assertReusableTtl(String productId, String orderId);
  InventoryReservationSnapshot hold(
      HoldInventoryReservationCommand command, String prepareMode);
  InventoryReservationSnapshot release(HoldInventoryReservationCommand command);
  InventoryReservationSnapshot confirm(ConfirmInventoryReservationCommand command);
}
