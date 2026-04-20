package com.memecommerce.product.app.policy;

import com.memecommerce.product.port.usecase.request.CreateProductDraftRequest;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class CreateProductPolicyImplV1 implements CreateProductPolicy {
  private final ProductContentPolicy contentPolicy;

  @Override
  public void validate(CreateProductDraftRequest request) {
    contentPolicy.validate(request.getName(), request.getDescription());
  }
}
