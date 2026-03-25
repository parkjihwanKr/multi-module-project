package com.memecommerce.product.port.repository;

import com.memecommerce.product.domain.entity.Product;

public interface ProductAtomicRepositoryV1 {
  Product updateSoldOut(String productId);
}
