package com.memecommerce.reservation.infra.export.service;

import com.memecommerce.reservation.domain.entity.InventoryReservation;
import com.memecommerce.reservation.domain.exception.InventoryReservationCustomException;
import com.memecommerce.reservation.domain.exception.InventoryReservationExceptionCode;
import com.memecommerce.reservation.infra.export.repository.ReservationQueryDdbOutboundAdapterV1;
import com.memecommerce.reservation.port.export.service.ReservationQueryOutboundPortV1;
import com.memecommerce.reservation.port.export.usecase.snapshot.ReservationSnapshot;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ReservationQueryOutboundPortImplV1 implements ReservationQueryOutboundPortV1 {

  private final ReservationQueryDdbOutboundAdapterV1 adapter;

  @Override
  public ReservationSnapshot findSnapshotById(String orderId) {
    InventoryReservation inventoryReservation = adapter.findById(orderId).orElseThrow(
        ()-> new InventoryReservationCustomException(InventoryReservationExceptionCode.NOT_FOUND));

    return ReservationSnapshot.from(inventoryReservation);
  }
}
