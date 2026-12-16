package com.memecommerce.product.contract.app;

import com.memecommerce.product.contract.usecase.request.PatchProductRequest;
import com.memecommerce.product.contract.usecase.request.PatchProductTagsRequest;
import com.memecommerce.product.contract.usecase.response.PatchProductResponse;
import com.memecommerce.product.contract.usecase.response.PatchProductTagsResponse;

public interface PatchProductApplicationServiceV1 {
  PatchProductResponse patch(PatchProductRequest request);

  PatchProductTagsResponse patchTags(PatchProductTagsRequest request);
}
