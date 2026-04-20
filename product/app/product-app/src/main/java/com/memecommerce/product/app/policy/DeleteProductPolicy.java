package com.memecommerce.product.app.policy;

import com.memecommerce.product.domain.entity.Product;

public interface DeleteProductPolicy {
  void validate(Product product, String userSub);
}
