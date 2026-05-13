package com.memecommerce.inventory.domain.exception;

import com.memecommerce.common.error.exception.BusinessException;

public class InventoryCustomException extends BusinessException {

  private final InventoryExceptionCode code;
  public InventoryCustomException(InventoryExceptionCode code){
    super(code.getErrorCode(), code.getMessage(), code.getHttpStatus());
    this.code = code;
  }

  public InventoryCustomException(InventoryExceptionCode code, String fields){
    super(code.getErrorCode(), code.getMessage() + fields, code.getHttpStatus());
    this.code = code;
  }
}

