package com.memecommerce.commerce.catalog.app.policy;

import com.memecommerce.commerce.catalog.domain.exception.CommerceCatalogCustomException;
import com.memecommerce.commerce.catalog.domain.exception.CommerceCatalogExceptionCode;
import com.memecommerce.commerce.catalog.port.usecase.request.GetCommerceCatalogSummaryRequest;

public final class CatalogPolicies {

  public void validateGetSummaryPage(GetCommerceCatalogSummaryRequest request) {
    if (request == null)
      throw new CommerceCatalogCustomException(CommerceCatalogExceptionCode.REQUIRED_SUMMARY_QUERY);
  }

}
