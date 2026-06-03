package com.memecommerce.product.app.policy.get;

import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.port.usecase.request.GetProductSummaryPageRequest;

public interface GetProductPolicy {
  boolean isOwner(Product product, String sub);
  void validateGetDetails(Product product, boolean canAccessDeletedProducts);
  void validateGetSummarizedProductPage(GetProductSummaryPageRequest request);
  void validateDuplicateName(String name);
}
