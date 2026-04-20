package com.memecommerce.product.app.policy;

import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.port.usecase.request.GetSummarizedProductPageRequest;

public interface QueryProductPolicy {
  boolean isOwner(Product product, String sub);
  void validateGetSummarizedProductPage(GetSummarizedProductPageRequest request);
  void validateDuplicateName(String name);
}
