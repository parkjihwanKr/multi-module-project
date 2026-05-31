package com.memecommerce.product.port.app;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.product.port.usecase.request.GetProductDetailsRequest;
import com.memecommerce.product.port.usecase.request.GetProductSummaryPageRequest;
import com.memecommerce.product.port.usecase.response.GetProductResponse;
import com.memecommerce.product.port.usecase.response.GetSummarizedProductResponse;

public interface GetProductApplicationServiceV1 {
  GetProductResponse getDetails(GetProductDetailsRequest request);
  PageResult<GetSummarizedProductResponse> getSummaryPage(
      GetProductSummaryPageRequest request);
}
