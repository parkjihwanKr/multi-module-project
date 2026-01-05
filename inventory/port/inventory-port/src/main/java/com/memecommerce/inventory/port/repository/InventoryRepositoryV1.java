package com.memecommerce.inventory.port.repository;

public interface InventoryRepositoryV1 {

  void increase(String productId, long stock);
  void decrease(String productId, long stock);
}
