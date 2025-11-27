package com.memecommerce.order.domain.port;

public interface InventoryPortV1 {
  void decreaseStock(String productId, Long requestQuantity);
}
