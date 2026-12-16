package com.memecommerce.cart.port.app;

import com.memecommerce.cart.port.usecase.request.CreateCartItemRequest;
import com.memecommerce.cart.port.usecase.request.GetCartSummaryPageRequest;
import com.memecommerce.cart.port.usecase.request.HardDeleteCartRequest;
import com.memecommerce.cart.port.usecase.response.CreateCartItemResponse;
import com.memecommerce.cart.port.usecase.response.GetCartSummaryPageResponse;
import com.memecommerce.common.pagination.PageResult;

public interface CartApplicationServiceV1 {
  CreateCartItemResponse createItem(CreateCartItemRequest request);
  PageResult<GetCartSummaryPageResponse> getSummaryPage(
      GetCartSummaryPageRequest request);
  void hardDelete(HardDeleteCartRequest request);
}
