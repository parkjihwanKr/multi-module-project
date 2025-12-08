package com.memecommerce.product.port.service;

public interface InventoryServiceV1 {
  void increase(String productId, Long stock);
  void decrease(String productId, Long stock);
}
