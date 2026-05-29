package com.memecommerce.product.app.policy.patch;

import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.port.usecase.request.PatchProductRequest;

public interface UpdateProductPolicy {
  void validate(Product before, PatchProductRequest request);
}
