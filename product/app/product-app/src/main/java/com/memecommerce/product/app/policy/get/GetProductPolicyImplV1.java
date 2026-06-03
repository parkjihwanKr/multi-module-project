package com.memecommerce.product.app.policy.get;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.product.app.policy.ProductContentPolicy;
import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.domain.entity.ProductStatus;
import com.memecommerce.product.port.usecase.request.GetProductSummaryPageRequest;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class GetProductPolicyImplV1 implements GetProductPolicy {

  private final ProductContentPolicy contentPolicy;

  @Override
  public boolean isOwner(Product product, String sub) {
    return product != null
        && sub != null
        && sub.equals(product.getUserSub());
  }

  @Override
  public void validateGetDetails(Product product, boolean canAccessDeletedProducts) {
    ValidationAssert.requireNonNull("product", product);

    if (product.getStatus() != ProductStatus.DELETED) return;
    if (!canAccessDeletedProducts) {
      throw new SecurityException("soft deleted product is not accessible for this role");
    }
  }

  @Override
  public void validateGetSummarizedProductPage(GetProductSummaryPageRequest request) {
    ValidationAssert.requireNonNull("request", request);

    if (request.getStatus() == null
        || !ProductStatus.DELETED.getCode().equalsIgnoreCase(request.getStatus())) {
      return;
    }
  }

  @Override
  public void validateDuplicateName(String name) {
    contentPolicy.validateName(name);
  }
}
