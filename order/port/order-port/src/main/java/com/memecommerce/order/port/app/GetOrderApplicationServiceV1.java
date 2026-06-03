package com.memecommerce.order.port.app;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.order.port.usecase.request.GetMyOrderPageRequest;
import com.memecommerce.order.port.usecase.request.GetMyProductOrderPageRequest;
import com.memecommerce.order.port.usecase.result.GetMyOrderResult;
import com.memecommerce.order.port.usecase.result.GetMyProductOrderResult;
import com.memecommerce.order.port.usecase.request.GetOrderRequest;
import com.memecommerce.order.port.usecase.response.GetOrderResponse;

public interface GetOrderApplicationServiceV1 {
  GetOrderResponse get(GetOrderRequest request);

  PageResult<GetMyOrderResult> getMySummarizedPage(GetMyOrderPageRequest request);

  PageResult<GetMyProductOrderResult> getMyProductSummarizedPage(
      GetMyProductOrderPageRequest request);
}
