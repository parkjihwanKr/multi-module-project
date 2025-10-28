package com.memecommerce.product.api.domain.service;

import com.memecommerce.product.api.domain.entity.ProductView;

public interface ProductServiceV1 {
  void create(ProductView productView, String userSub);
}
