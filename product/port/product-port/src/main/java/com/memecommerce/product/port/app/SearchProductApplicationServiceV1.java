package com.memecommerce.product.port.app;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.product.port.usecase.request.SearchProductsRequest;
import com.memecommerce.product.port.usecase.response.SearchProductsResponse;

public interface SearchProductApplicationServiceV1 {
  PageResult<SearchProductsResponse> search(SearchProductsRequest request);
}
