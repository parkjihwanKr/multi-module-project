package com.memecommerce.product.domain.exception;

import com.memecommerce.common.domain.exception.DomainException;

public class ProductCustomException extends DomainException {
  private final ProductExceptionCode code;
  public ProductExceptionCode getCode() {
    return code;
  }

  public ProductCustomException(ProductExceptionCode code){
    super(code.getErrorCode(), code.getMessage(), code.getHttpStatus());
    this.code = code;
  }

  public ProductCustomException(ProductExceptionCode code, String customMessage){
    super(code.getErrorCode(), customMessage, code.getHttpStatus());
    this.code = code;
  }
}
