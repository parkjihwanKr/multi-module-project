package com.memecommerce.product.domain.service;

import com.memecommerce.product.domain.converter.ProductCreateSpec;
import com.memecommerce.product.domain.entity.Product;
import java.util.List;

public interface ProductServiceV1 {
  void create(ProductCreateSpec createSpec, String userSub,
      List<Product.FileRef> productFileRefs);
}
