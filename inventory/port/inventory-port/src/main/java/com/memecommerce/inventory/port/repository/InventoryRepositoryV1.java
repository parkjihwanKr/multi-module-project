package com.memecommerce.inventory.port.repository;

import com.memecommerce.inventory.domain.entity.Inventory;
import java.util.Optional;

@Deprecated(since = "2026-01-24", forRemoval = true)
public interface InventoryRepositoryV1 {

  void increase(String productId, long stock);
  Inventory decrease(String productId, long stock);
  Optional<Inventory> findById(String productId);
  void create(Inventory inventory);
  Inventory overwrite(String productId, long stock);
}
