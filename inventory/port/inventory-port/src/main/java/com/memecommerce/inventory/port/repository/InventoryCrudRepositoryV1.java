package com.memecommerce.inventory.port.repository;


import com.memecommerce.inventory.domain.entity.Inventory;
import java.util.Optional;

public interface InventoryCrudRepositoryV1 {
  Optional<Inventory> findById(String productId);
  void restock(Inventory inventory);         // attribute_not_exists 기반 “최초 생성”
  void put(Inventory inventory);            // 필요하면 전체 덮어쓰기(일반 put)
  // Inventory decrease(String productId, Long quantity);
}

