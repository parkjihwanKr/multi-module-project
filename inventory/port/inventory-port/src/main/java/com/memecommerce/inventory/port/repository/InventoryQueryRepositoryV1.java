package com.memecommerce.inventory.port.repository;


import com.memecommerce.inventory.domain.entity.Inventory;
import java.util.Optional;

public interface InventoryQueryRepositoryV1 {
  Optional<Inventory> findById(String productId);
}

