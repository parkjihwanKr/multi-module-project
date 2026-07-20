package com.memecommerce.product.contract.app;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.product.contract.usecase.request.GetProductDetailsRequest;
import com.memecommerce.product.contract.usecase.request.GetProductSummaryPageRequest;
import com.memecommerce.product.contract.usecase.response.GetProductResponse;
import com.memecommerce.product.contract.usecase.response.GetProductSummaryResponse;

public interface GetProductApplicationServiceV1 {
  GetProductResponse getDetails(GetProductDetailsRequest request);
  PageResult<GetProductSummaryResponse> getSummaryPage(
      GetProductSummaryPageRequest request);
  void checkDuplicateName(String name);
}
