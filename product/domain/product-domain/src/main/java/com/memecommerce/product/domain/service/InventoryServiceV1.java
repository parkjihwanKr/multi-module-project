package com.memecommerce.product.domain.service;

public interface InventoryServiceV1 {
  void increase(String productId, int stock);
  void decrease(String productId, int stock);
}
