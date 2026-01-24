package com.memecommerce.reservation.port.export;

import java.util.OptionalLong;

public interface InventoryReservationQueryOutboundPortV1 {
  OptionalLong findHeldQty(String orderId);
}
