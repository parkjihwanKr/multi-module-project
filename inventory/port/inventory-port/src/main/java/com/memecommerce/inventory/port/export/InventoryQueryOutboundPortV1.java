package com.memecommerce.inventory.port.export;

import com.memecommerce.inventory.port.snapshot.InventorySnapshot;

public interface InventoryQueryOutboundPortV1 {
  InventorySnapshot create(String productId, Long quantity);
  InventorySnapshot findByProductId(String productId);
}
