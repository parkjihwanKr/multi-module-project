package com.memecommerce.inventory.port.export.service;

import com.memecommerce.inventory.port.export.snapshot.InventorySnapshot;

public interface InventoryQueryOutboundPortV1 {
  default InventorySnapshot getSummary(String productId, java.util.List<String> inventoryIds) {
    if (inventoryIds == null || inventoryIds.isEmpty()) return getById(productId);
    long available = 0, reserved = 0, total = 0;
    for (String inventoryId : inventoryIds) {
      InventorySnapshot variant = getById(inventoryId);
      available = Math.addExact(available, variant.getAvailableQty());
      reserved = Math.addExact(reserved, variant.getReservedQty());
      total = Math.addExact(total, variant.getTotalQty());
    }
    return InventorySnapshot.of(productId, available, reserved, total, 0L);
  }
  InventorySnapshot getById(String productId);
}
