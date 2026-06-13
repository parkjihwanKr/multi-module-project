package com.memecommerce.order.port.app;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.order.port.usecase.request.GetMyOrderPageRequest;
import com.memecommerce.order.port.usecase.request.GetMyItemOrderPageRequest;
import com.memecommerce.order.port.usecase.response.GetMyOrderResponse;
import com.memecommerce.order.port.usecase.response.GetMyItemOrderResponse;
import com.memecommerce.order.port.usecase.request.GetOrderRequest;
import com.memecommerce.order.port.usecase.response.GetOrderResponse;

public interface GetOrderApplicationServiceV1 {
  GetOrderResponse get(GetOrderRequest request);
  PageResult<GetMyOrderResponse> getMySummaryPage(GetMyOrderPageRequest request);
  PageResult<GetMyItemOrderResponse> getMyItemSummaryPage(
      GetMyItemOrderPageRequest request);
}
