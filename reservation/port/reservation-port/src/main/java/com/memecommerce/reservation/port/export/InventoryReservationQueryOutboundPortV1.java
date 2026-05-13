package com.memecommerce.reservation.port.export;

import com.memecommerce.reservation.port.usecase.query.GetInventoryReservationQuery;
import com.memecommerce.reservation.port.usecase.snapshot.InventoryReservationSnapshot;

public interface InventoryReservationQueryOutboundPortV1 {
  InventoryReservationSnapshot get(GetInventoryReservationQuery query);
}
