package com.memecommerce.inventory.port.export;

import com.memecommerce.inventory.port.snapshot.InventorySnapshot;

public interface InventoryCommandOutboundPortV1 {
  InventorySnapshot applyReservedDelta(String productId, long delta);
}
