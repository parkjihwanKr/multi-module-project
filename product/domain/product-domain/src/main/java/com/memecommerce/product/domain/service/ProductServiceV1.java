package com.memecommerce.product.domain.service;

import com.memecommerce.product.domain.entity.ProductView;

public interface ProductServiceV1 {
  void create(ProductView productView, String userSub);
}
