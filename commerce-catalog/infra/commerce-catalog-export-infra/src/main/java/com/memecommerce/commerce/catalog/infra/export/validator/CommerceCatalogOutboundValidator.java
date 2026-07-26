package com.memecommerce.commerce.catalog.infra.export.validator;

import com.memecommerce.commerce.catalog.domain.exception.CommerceCatalogCustomException;
import com.memecommerce.commerce.catalog.domain.exception.CommerceCatalogExceptionCode;

public class CommerceCatalogOutboundValidator {

  public void validateFindByTarget(String targetId, String targetType) {
    if (targetId == null || targetId.isBlank() || targetType == null || targetType.isBlank()) {
      throw new CommerceCatalogCustomException(CommerceCatalogExceptionCode.REQUIRED_FIELDS);
    }
  }
}
