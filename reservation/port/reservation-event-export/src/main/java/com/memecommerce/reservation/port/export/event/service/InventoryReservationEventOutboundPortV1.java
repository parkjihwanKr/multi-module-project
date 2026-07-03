package com.memecommerce.reservation.port.export.event.service;

import com.memecommerce.reservation.port.export.event.command.ConfirmInventoryReservationEventCommand;
import com.memecommerce.reservation.port.export.event.command.HoldInventoryReservationEventCommand;
import com.memecommerce.reservation.port.export.event.command.ReleaseInventoryReservationEventCommand;

public interface InventoryReservationEventOutboundPortV1 {
  void hold(HoldInventoryReservationEventCommand command);
  void confirm(ConfirmInventoryReservationEventCommand command);
  void release(ReleaseInventoryReservationEventCommand command);
}
