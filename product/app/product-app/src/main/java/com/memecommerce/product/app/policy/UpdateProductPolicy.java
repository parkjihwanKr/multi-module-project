package com.memecommerce.product.app.policy;

import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.port.usecase.request.UpdateProductRequest;

public interface UpdateProductPolicy {
  void validate(Product before, UpdateProductRequest request);
}
