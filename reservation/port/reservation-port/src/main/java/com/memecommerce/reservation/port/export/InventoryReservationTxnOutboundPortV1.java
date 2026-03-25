package com.memecommerce.reservation.port.export;

import com.memecommerce.reservation.port.usecase.command.HoldInventoryReservationCommand;
import com.memecommerce.reservation.port.usecase.snapshot.InventoryReservationSnapshot;

public interface InventoryReservationTxnOutboundPortV1 {
  InventoryReservationSnapshot hold(
      HoldInventoryReservationCommand command, String prepareMode);
}
