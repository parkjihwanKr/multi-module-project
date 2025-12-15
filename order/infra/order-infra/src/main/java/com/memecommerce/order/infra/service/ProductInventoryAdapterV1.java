package com.memecommerce.order.infra.service;

import com.memecommerce.product.port.repository.ProductRepositoryV1;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ProductInventoryAdapterV1 implements
    com.memecommerce.order.port.adapter.ProductInventoryAdapterV1 {

  private final ProductRepositoryV1 productRepository;
  @Override
  public void decreaseStock(String productId, Long requestQuantity) {
    productRepository.decreaseQuantity(productId, requestQuantity);
  }
}
