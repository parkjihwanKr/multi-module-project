package com.memecommerce.product.port.app;

import com.memecommerce.product.port.usecase.request.PatchHotDealProductRequest;
import com.memecommerce.product.port.usecase.request.RegisterHotDealProductRequest;
import com.memecommerce.product.port.usecase.response.PatchHotDealProductResponse;
import com.memecommerce.product.port.usecase.response.RegisterHotDealProductResponse;

public interface ProductHotDealApplicationServiceV1 {
  RegisterHotDealProductResponse register(RegisterHotDealProductRequest request);
  PatchHotDealProductResponse patch(PatchHotDealProductRequest request);
}
