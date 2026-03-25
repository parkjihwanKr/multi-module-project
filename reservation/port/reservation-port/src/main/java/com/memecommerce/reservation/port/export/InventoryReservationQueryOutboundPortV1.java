package com.memecommerce.reservation.port.export;

import com.memecommerce.reservation.port.usecase.query.GetInventoryReservationQuery;
import com.memecommerce.reservation.port.usecase.query.ReleaseInventoryReservationQuery;
import com.memecommerce.reservation.port.usecase.snapshot.InventoryReservationSnapshot;
import java.util.OptionalLong;

public interface InventoryReservationQueryOutboundPortV1 {
  OptionalLong findHeldQty(String orderId);
  InventoryReservationSnapshot find(GetInventoryReservationQuery query);
  // InventoryReservationSnapshot release(ReleaseInventoryReservationQuery query);
}
