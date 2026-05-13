package com.memecommerce.product.app;

import com.memecommerce.product.app.policy.ProductPolicies;
import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.port.app.ProductHotDealApplicationServiceV1;
import com.memecommerce.product.port.service.ProductQueryServiceV1;
import com.memecommerce.product.port.usecase.request.PatchHotDealProductRequest;
import com.memecommerce.product.port.usecase.request.RegisterHotDealProductRequest;
import com.memecommerce.product.port.usecase.response.PatchHotDealProductResponse;
import com.memecommerce.product.port.usecase.response.RegisterHotDealProductResponse;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ProductHotDealApplicationServiceImplV1
    implements ProductHotDealApplicationServiceV1 {

  private final ProductQueryServiceV1 queryService;
  private final ProductPolicies policies;

  @Override
  public RegisterHotDealProductResponse register(RegisterHotDealProductRequest request){
    // 1) 상품 존재하는지?
    Product before = queryService.getById(request.getProductId());


    return RegisterHotDealProductResponse.requested(request);
  }

  @Override
  public PatchHotDealProductResponse patch(PatchHotDealProductRequest request) {
    return PatchHotDealProductResponse.requested(request);
  }
}
