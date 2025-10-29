package com.memecommerce.product.api.domain.service;

import com.memecommerce.product.api.domain.entity.ProductView;
import com.memecommerce.product.api.domain.repository.ProductRepositoryV1;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ProductServiceImplV1 implements ProductServiceV1{
  private final ProductRepositoryV1 productRepository;

  @Override
  public void create(ProductView productView, String userSub) {}
}
