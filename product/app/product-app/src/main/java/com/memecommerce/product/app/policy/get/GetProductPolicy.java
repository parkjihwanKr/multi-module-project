package com.memecommerce.product.app.policy.get;

import com.memecommerce.product.contract.usecase.request.GetProductSummaryPageRequest;
import com.memecommerce.product.domain.entity.Product;

public interface GetProductPolicy {
  boolean isOwner(Product product, String sub);
  void validateGetSummarizedProductPage(GetProductSummaryPageRequest request);
  void validateDuplicateName(String name);
}
