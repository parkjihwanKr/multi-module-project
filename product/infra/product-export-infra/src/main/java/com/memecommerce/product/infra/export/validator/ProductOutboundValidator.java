package com.memecommerce.product.infra.export.validator;

import com.memecommerce.product.domain.exception.ProductCustomException;
import com.memecommerce.product.domain.exception.ProductExceptionCode;

public class ProductOutboundValidator {
  public void requireNonBlank(String fieldName, String value) {
    if (value == null || value.isBlank()) {
      throw new ProductCustomException(ProductExceptionCode.REQUIRED_FIELDS, fieldName);
    }
  }

  public void validateSub(String sub){
    requireNonNull("sub", sub);
  }

  public void requireNonNull(String fieldName, Object value) {
    if (value == null) {
      throw new ProductCustomException(ProductExceptionCode.REQUIRED_FIELDS, fieldName);
    }
  }
}
