package com.memecommerce.product.infra.service;

import com.memecommerce.product.port.repository.ProductRepositoryV1;
import com.memecommerce.product.port.service.InventoryServiceV1;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class InventoryServiceImplV1 implements InventoryServiceV1 {

  private final ProductRepositoryV1 productRepository;

  @Override
  public void increase(String productId, Long stock){
    isPositive(stock, "quantity");
    productRepository.increaseQuantity(productId, stock);
  }

  @Override
  public void decrease(String productId, Long stock){
    isPositive(stock, "quantity");
    productRepository.decreaseQuantity(productId, stock);
  }

  private void isPositive(Long number, String fieldName){
    if(number <= 0)
      throw new IllegalArgumentException(fieldName+"(은)는 양수여야 합니다.");
  }
}
