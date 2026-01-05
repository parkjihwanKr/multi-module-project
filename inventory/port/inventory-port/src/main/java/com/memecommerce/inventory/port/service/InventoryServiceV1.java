package com.memecommerce.inventory.port.service;

import com.memecommerce.inventory.port.snapshot.InventorySnapshot;

public interface InventoryServiceV1 {
  InventorySnapshot increaseStock(String productId, long stock);
  InventorySnapshot decreaseStock(String productId, long stock);
}
