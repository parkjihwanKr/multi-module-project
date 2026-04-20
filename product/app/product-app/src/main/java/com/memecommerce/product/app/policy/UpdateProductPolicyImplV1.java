package com.memecommerce.product.app.policy;

import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.domain.entity.ProductStatus;
import com.memecommerce.product.domain.exception.ProductCustomException;
import com.memecommerce.product.domain.exception.ProductExceptionCode;
import com.memecommerce.product.port.usecase.request.UpdateProductRequest;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class UpdateProductPolicyImplV1 implements UpdateProductPolicy {
  private final ProductContentPolicy contentPolicy;

  @Override
  public void validate(Product before, UpdateProductRequest request) {
    if (!before.getUserSub().equals(request.getUserSub())) {
      throw new ProductCustomException(ProductExceptionCode.NOT_MATCH_OWNER);
    }
    if (before.getStatus() != ProductStatus.REVIEW_PENDING) {
      throw new ProductCustomException(ProductExceptionCode.NOT_ALLOW_UPDATE_STATUS);
    }
    contentPolicy.validate(request.getName(), request.getDescription());
  }
}
