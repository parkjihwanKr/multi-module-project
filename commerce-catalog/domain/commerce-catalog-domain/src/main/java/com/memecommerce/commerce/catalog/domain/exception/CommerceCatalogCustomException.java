package com.memecommerce.commerce.catalog.domain.exception;

import com.memecommerce.common.error.exception.BusinessException;
import lombok.Getter;

@Getter
public class CommerceCatalogCustomException extends BusinessException {

  public CommerceCatalogCustomException(CommerceCatalogExceptionCode ex){
    super(ex.getCode(), ex.getMessage(), ex.getStatus());
  }

  public CommerceCatalogCustomException(CommerceCatalogExceptionCode ex, String customMessage){
    super(ex.getCode(), customMessage, ex.getStatus());
  }
}

