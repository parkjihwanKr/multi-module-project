package com.memecommerce.order.port.adapter;

public interface ProductInventoryAdapterV1 {
  void decreaseStock(String productId, Long requestQuantity);
}
