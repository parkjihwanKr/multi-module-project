package com.memecommerce.product.app.policy;

import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.domain.exception.ProductCustomException;
import com.memecommerce.product.domain.exception.ProductExceptionCode;

public class DeleteProductPolicyImplV1 implements DeleteProductPolicy {
  @Override
  public void validate(Product product, String userSub) {
    if (!product.getUserSub().equals(userSub)) {
      throw new ProductCustomException(ProductExceptionCode.NOT_MATCH_OWNER);
    }
  }
}
