package com.memecommerce.product.app.policy.create;

import com.memecommerce.product.port.usecase.request.CreateProductDraftRequest;

public interface CreateProductPolicy {
  void validate(CreateProductDraftRequest request);
}
