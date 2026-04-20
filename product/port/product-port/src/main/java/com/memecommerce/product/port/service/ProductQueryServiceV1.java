package com.memecommerce.product.port.service;

import com.memecommerce.product.domain.entity.Product;

public interface ProductQueryServiceV1 {
  void assertNameNotDuplicated(String name);
  Product getById(String id);
}
