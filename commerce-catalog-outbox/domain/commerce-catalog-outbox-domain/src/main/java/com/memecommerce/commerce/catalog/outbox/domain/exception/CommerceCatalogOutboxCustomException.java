package com.memecommerce.commerce.catalog.domain.exception;

import com.memecommerce.commerce.catalog.outbox.domain.exception.CommerceCatalogOutboxExceptionCode;
import com.memecommerce.common.error.exception.BusinessException;
import lombok.Getter;

@Getter
public class CommerceCatalogOutboxCustomException extends BusinessException {

  public CommerceCatalogOutboxCustomException(CommerceCatalogOutboxExceptionCode ex){
    super(ex.getCode(), ex.getMessage(), ex.getStatus());
  }

  public CommerceCatalogOutboxCustomException(CommerceCatalogOutboxExceptionCode ex, String customMessage){
    super(ex.getCode(), customMessage, ex.getStatus());
  }
}

