package com.memecommerce.product.app.policy.get;

import com.memecommerce.product.app.policy.ProductContentPolicy;
import com.memecommerce.product.contract.usecase.request.GetProductSummaryPageRequest;
import com.memecommerce.product.domain.entity.Product;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class GetProductPolicyImplV1 implements GetProductPolicy {
  private final ProductContentPolicy contentPolicy;

  @Override
  public boolean isOwner(Product product, String sub) {
    return sub != null && sub.equals(product.getUserSub());
  }

  @Override
  public void validateGetSummarizedProductPage(GetProductSummaryPageRequest request) {
    // Public/private paging is controlled by downstream query logic.
  }

  @Override
  public void validateDuplicateName(String name) {
    contentPolicy.validateName(name);
  }
}
