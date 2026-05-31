package com.memecommerce.product.app.policy.approve;

import com.memecommerce.product.domain.entity.ProductStatus;
import com.memecommerce.product.domain.exception.ProductCustomException;
import com.memecommerce.product.domain.exception.ProductExceptionCode;

public class ApproveRejectProductPolicyImplV1 implements ApproveRejectProductPolicy {

  @Override
  public void validate(ProductStatus status) {
    if (status != ProductStatus.REVIEW_PENDING) {
      throw new ProductCustomException(ProductExceptionCode.NOT_ALLOW_UPDATE_STATUS);
    }
  }
}
