package com.memecommerce.product.port.app;

import com.memecommerce.product.port.usecase.request.PatchProductRequest;
import com.memecommerce.product.port.usecase.response.PatchProductResponse;

public interface PatchProductApplicationServiceV1 {
  PatchProductResponse update(PatchProductRequest request);
}
