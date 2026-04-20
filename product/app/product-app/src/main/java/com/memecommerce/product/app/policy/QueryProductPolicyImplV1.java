package com.memecommerce.product.app.policy;

import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.port.usecase.request.GetSummarizedProductPageRequest;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class QueryProductPolicyImplV1 implements QueryProductPolicy {
  private final ProductContentPolicy contentPolicy;

  @Override
  public boolean isOwner(Product product, String sub) {
    return sub != null && sub.equals(product.getUserSub());
  }

  @Override
  public void validateGetSummarizedProductPage(GetSummarizedProductPageRequest request) {
    // Public/private paging is controlled by downstream query logic.
  }

  @Override
  public void validateDuplicateName(String name) {
    contentPolicy.validateName(name);
  }
}
