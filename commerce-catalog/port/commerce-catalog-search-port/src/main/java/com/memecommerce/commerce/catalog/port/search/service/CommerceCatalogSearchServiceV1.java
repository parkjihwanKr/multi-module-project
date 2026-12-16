package com.memecommerce.commerce.catalog.port.search.service;

import com.memecommerce.commerce.catalog.port.search.usecase.request.SearchCatalogsRequest;
import com.memecommerce.commerce.catalog.port.search.usecase.response.SearchCatalogsResponse;
import com.memecommerce.common.pagination.PageResult;

public interface CommerceCatalogSearchServiceV1 {
  PageResult<SearchCatalogsResponse> search(SearchCatalogsRequest request);
}
