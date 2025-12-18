package com.memecommerce.order.infra.service;

import com.memecommerce.order.port.adapter.ProductInventoryAdapterV1;
import com.memecommerce.product.port.repository.ProductRepositoryV1;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ProductInventoryAdapterImplV1 implements ProductInventoryAdapterV1 {

  private final ProductRepositoryV1 productRepository;

  @Override
  public void decreaseStock(String productId, Long requestQuantity) {
    if (requestQuantity == null || requestQuantity <= 0)
      throw new IllegalArgumentException("requestQuantity must be positive");
    productRepository.decreaseQuantity(productId, requestQuantity);
  }
}
