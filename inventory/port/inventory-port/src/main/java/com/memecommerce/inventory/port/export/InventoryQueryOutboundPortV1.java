package com.memecommerce.inventory.port.export;

import com.memecommerce.inventory.port.usecase.snapshot.InventorySnapshot;

public interface InventoryQueryOutboundPortV1 {
  InventorySnapshot getById(String productId);
}
