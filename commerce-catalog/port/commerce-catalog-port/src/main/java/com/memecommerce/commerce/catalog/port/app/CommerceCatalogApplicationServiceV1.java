package com.memecommerce.commerce.catalog.port.app;

import com.memecommerce.commerce.catalog.port.usecase.request.GetCommerceCatalogSummaryRequest;
import com.memecommerce.commerce.catalog.port.usecase.request.GetEmojiItemSummaryRequest;
import com.memecommerce.commerce.catalog.port.usecase.request.SearchCatalogsRequest;
import com.memecommerce.commerce.catalog.port.usecase.response.GetCommerceCatalogSummaryResponse;
import com.memecommerce.commerce.catalog.port.usecase.response.GetEmojiItemSummaryResponse;
import com.memecommerce.commerce.catalog.port.usecase.response.SearchCatalogsResponse;
import com.memecommerce.common.pagination.PageResult;

public interface CommerceCatalogApplicationServiceV1 {
  PageResult<GetCommerceCatalogSummaryResponse> getSummaryPage(
      GetCommerceCatalogSummaryRequest request);
  PageResult<GetEmojiItemSummaryResponse> getEmojiItemSummaryPage(
      GetEmojiItemSummaryRequest request);
  PageResult<SearchCatalogsResponse> search(SearchCatalogsRequest request);
}
