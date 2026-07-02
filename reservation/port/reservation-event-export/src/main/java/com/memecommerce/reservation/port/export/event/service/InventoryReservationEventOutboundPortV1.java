package com.memecommerce.reservation.port.export.event.service;

import com.memecommerce.reservation.port.export.event.command.ConfirmInventoryReservationEventCommand;
import com.memecommerce.reservation.port.export.event.command.HoldInventoryReservationEventCommand;
import com.memecommerce.reservation.port.export.event.command.ReleaseInventoryReservationEventCommand;

public interface InventoryReservationEventOutboundPortV1 {
  default void hold(HoldInventoryReservationEventCommand command) {
    throw new UnsupportedOperationException(
        "Inventory reservation hold event is not implemented yet.");
  }

  default void confirm(ConfirmInventoryReservationEventCommand command) {
    throw new UnsupportedOperationException(
        "Inventory reservation confirm event is not implemented yet.");
  }

  default void release(ReleaseInventoryReservationEventCommand command) {
    throw new UnsupportedOperationException(
        "Inventory reservation release event is not implemented yet.");
  }
}
