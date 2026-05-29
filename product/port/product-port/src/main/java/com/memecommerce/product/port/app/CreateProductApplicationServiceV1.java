package com.memecommerce.product.port.app;

import com.memecommerce.product.port.usecase.request.CreateProductDraftRequest;
import com.memecommerce.product.port.usecase.response.CreateProductDraftResponse;

public interface CreateProductApplicationServiceV1 {
  CreateProductDraftResponse createDraft(CreateProductDraftRequest request);
}
