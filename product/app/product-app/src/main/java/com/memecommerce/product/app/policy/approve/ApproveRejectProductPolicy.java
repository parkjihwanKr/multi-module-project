package com.memecommerce.product.app.policy.approve;

import com.memecommerce.product.domain.entity.ProductStatus;

public interface ApproveRejectProductPolicy {
  void validate(ProductStatus status);
}
