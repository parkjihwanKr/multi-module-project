package com.memecommerce.product.port.app;

import com.memecommerce.product.port.usecase.request.PatchProductRequest;
import com.memecommerce.product.port.usecase.request.PatchProductTagsRequest;
import com.memecommerce.product.port.usecase.response.PatchProductResponse;
import com.memecommerce.product.port.usecase.response.PatchProductTagsResponse;

public interface PatchProductApplicationServiceV1 {
  PatchProductResponse update(PatchProductRequest request);
  PatchProductTagsResponse patchTags(PatchProductTagsRequest request);
}
