package com.memecommerce.inventory.port.export;

import com.memecommerce.inventory.port.snapshot.InventorySnapshot;

public interface InventoryQueryOutboundPortV1 {
  InventorySnapshot getById(String productId);
}
