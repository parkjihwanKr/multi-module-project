package com.memecommerce.reservation.port.export.service;

import com.memecommerce.reservation.port.export.usecase.command.HoldReservationCommand;
import com.memecommerce.reservation.port.export.usecase.command.ReleaseReservationCommand;
import com.memecommerce.reservation.port.export.usecase.snapshot.ReservationSnapshot;

public interface ReservationCommandOutboundPortV1 {
  ReservationSnapshot release(ReleaseReservationCommand command);
  ReservationSnapshot hold(HoldReservationCommand command);
}
