package com.memecommerce.reservation.infra.export.service;

import com.memecommerce.reservation.domain.entity.InventoryReservation;
import com.memecommerce.reservation.infra.export.repository.ReservationCommandOutboundDdbAdapterV1;
import com.memecommerce.reservation.port.export.service.ReservationCommandOutboundPortV1;
import com.memecommerce.reservation.port.export.usecase.command.HoldReservationCommand;
import com.memecommerce.reservation.port.export.usecase.command.ReleaseReservationCommand;
import com.memecommerce.reservation.port.export.usecase.snapshot.ReservationSnapshot;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ReservationCommandOutboundPortImplV1 implements ReservationCommandOutboundPortV1 {

  private final Clock clock;
  private final ReservationCommandOutboundDdbAdapterV1 adapter;

  @Override
  public ReservationSnapshot release(ReleaseReservationCommand command){
    InventoryReservation reservation = adapter.release(command, getNow());
    return ReservationSnapshot.from(reservation);
  }

  @Override
  public ReservationSnapshot hold(HoldReservationCommand command) {
    InventoryReservation reservation = adapter.hold(command, getNow());
    return ReservationSnapshot.from(reservation);
  }

  private Instant getNow(){
    return Instant.now(clock);
  }
}
