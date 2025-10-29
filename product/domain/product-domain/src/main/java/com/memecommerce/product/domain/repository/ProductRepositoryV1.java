package com.memecommerce.product.domain.repository;

import com.memecommerce.product.domain.entity.Product;

public interface ProductRepositoryV1 {
  void createOne(Product product, String userSub);

}
