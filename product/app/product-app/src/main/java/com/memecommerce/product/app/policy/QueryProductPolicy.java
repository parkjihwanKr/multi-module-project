package com.memecommerce.product.app.policy;

import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.port.usecase.request.GetProductSummaryPageRequest;

public interface QueryProductPolicy {
  boolean isOwner(Product product, String sub);
  void validateGetSummarizedProductPage(GetProductSummaryPageRequest request);
  void validateDuplicateName(String name);
}
