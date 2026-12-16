package com.memecommerce.commerce.catalog.port.app;

import com.memecommerce.commerce.catalog.port.usecase.request.GetCommerceCatalogSummaryRequest;
import com.memecommerce.commerce.catalog.port.usecase.response.GetCommerceCatalogItemResponse;
import com.memecommerce.commerce.catalog.port.usecase.response.GetCommerceCatalogSummaryResponse;
import com.memecommerce.common.pagination.PageResult;

public interface CommerceCatalogApplicationServiceV1 {
  PageResult<GetCommerceCatalogSummaryResponse> getSummaryPage(
      GetCommerceCatalogSummaryRequest request);
  GetCommerceCatalogItemResponse getItem(String id);
  void checkDuplicateName(String name);
}
