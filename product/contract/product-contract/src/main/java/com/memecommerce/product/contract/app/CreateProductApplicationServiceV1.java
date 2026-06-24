package com.memecommerce.product.contract.app;

import com.memecommerce.product.contract.usecase.request.CreateProductDraftRequest;
import com.memecommerce.product.contract.usecase.response.CreateProductDraftResponse;

public interface CreateProductApplicationServiceV1 {
  CreateProductDraftResponse createDraft(CreateProductDraftRequest request);
}
