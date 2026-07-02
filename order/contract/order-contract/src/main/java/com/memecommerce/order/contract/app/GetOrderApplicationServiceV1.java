package com.memecommerce.order.contract.app;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.order.contract.usecase.request.GetMyItemOrderPageRequest;
import com.memecommerce.order.contract.usecase.request.GetMyOrderPageRequest;
import com.memecommerce.order.contract.usecase.request.GetOrderRequest;
import com.memecommerce.order.contract.usecase.response.GetMyItemOrderResponse;
import com.memecommerce.order.contract.usecase.response.GetMyOrderResponse;
import com.memecommerce.order.contract.usecase.response.GetOrderResponse;

public interface GetOrderApplicationServiceV1 {
  GetOrderResponse get(GetOrderRequest request);
  PageResult<GetMyOrderResponse> getMySummaryPage(GetMyOrderPageRequest request);
  PageResult<GetMyItemOrderResponse> getMyItemSummaryPage(
      GetMyItemOrderPageRequest request);
}
