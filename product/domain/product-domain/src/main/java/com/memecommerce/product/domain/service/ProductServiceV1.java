package com.memecommerce.product.domain.service;

import com.memecommerce.product.domain.converter.ProductCreateSpec;
import com.memecommerce.product.domain.entity.Product;

public interface ProductServiceV1 {
  Product create(ProductCreateSpec createSpec);
}
