package com.memecommerce.infra.order.service;

import com.memecommerce.product.domain.repository.ProductRepositoryV1;
import com.memecommerce.order.domain.port.InventoryPortV1;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class InventoryPortImplV1 implements InventoryPortV1 {

  private final ProductRepositoryV1 productRepository;
  @Override
  public void decreaseStock(String productId, Long requestQuantity) {
    productRepository.decreaseQuantity(productId, requestQuantity.intValue());
  }
}
