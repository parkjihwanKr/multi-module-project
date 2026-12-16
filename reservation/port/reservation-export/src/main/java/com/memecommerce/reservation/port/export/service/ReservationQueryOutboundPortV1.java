package com.memecommerce.reservation.port.export.service;

import com.memecommerce.reservation.port.export.usecase.snapshot.ReservationSnapshot;

public interface ReservationQueryOutboundPortV1 {
  ReservationSnapshot findSnapshotById(String orderId);
}
