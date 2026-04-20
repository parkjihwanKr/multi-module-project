package com.memecommerce.product.port.repository;

import com.memecommerce.product.domain.entity.Product;
import java.util.Optional;

public interface ProductQueryRepositoryV1 {
  Optional<Product> findById(String productId);
  void assertNameNotDuplicated(String name);
}
