package com.memecommerce.inventory.port.repository;

import com.memecommerce.inventory.domain.entity.Inventory;

public interface InventoryTxnRepositoryV1 {
  Inventory decrease(String productId, long stock);
  Inventory increase(String productId, long stock);
  Inventory overwrite(String productId, long stock);
}
