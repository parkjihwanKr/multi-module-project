package com.memecommerce.product.app.policy;

import com.memecommerce.product.port.usecase.request.CreateProductDraftRequest;

public interface CreateProductPolicy {
  void validate(CreateProductDraftRequest request);
}
