package com.memecommerce.inventory.port.export.service;

import com.memecommerce.inventory.port.export.snapshot.InventorySnapshot;

public interface InventoryQueryOutboundPortV1 {
  InventorySnapshot getById(String productId);
}
