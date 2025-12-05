package com.memecommerce.product.domain.exception;

import com.memecommerce.common.exception.CustomException;

public class ProductCustomException extends CustomException {
  public ProductCustomException(ProductExceptionCode e){
    super(e.getHttpStatus(), e.getErrorCode(), e.getMessage());
  }

  public ProductCustomException(ProductExceptionCode e, String customMessage){
    super(e.getHttpStatus(), e.getErrorCode(), customMessage);
  }
}
