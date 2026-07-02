package com.memecommerce.order.contract.app;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.order.contract.usecase.request.CancelOrderRequest;
import com.memecommerce.order.contract.usecase.request.CreateOrderFromCartRequest;
import com.memecommerce.order.contract.usecase.request.DeleteRestoreOrderRequest;
import com.memecommerce.order.contract.usecase.request.GetMyItemOrderPageRequest;
import com.memecommerce.order.contract.usecase.request.GetMyOrderPageRequest;
import com.memecommerce.order.contract.usecase.request.GetOrderRequest;
import com.memecommerce.order.contract.usecase.request.PrepareOrderRequest;
import com.memecommerce.order.contract.usecase.request.RefundOrderRequest;
import com.memecommerce.order.contract.usecase.response.CancelOrderResponse;
import com.memecommerce.order.contract.usecase.response.CreateOrderFromCartResponse;
import com.memecommerce.order.contract.usecase.response.GetMyItemOrderResponse;
import com.memecommerce.order.contract.usecase.response.GetMyOrderResponse;
import com.memecommerce.order.contract.usecase.response.GetOrderResponse;
import com.memecommerce.order.contract.usecase.response.PrepareOrderResponse;
import com.memecommerce.order.contract.usecase.response.RefundOrderResponse;

public interface OrderApplicationServiceV2 {
  PrepareOrderResponse prepare(PrepareOrderRequest request);
  CancelOrderResponse cancel(CancelOrderRequest request);
  PageResult<GetMyOrderResponse> getMySummaryPage(GetMyOrderPageRequest request);
  PageResult<GetMyItemOrderResponse> getMyItemSummaryPage(
      GetMyItemOrderPageRequest request);
  RefundOrderResponse refund(RefundOrderRequest request);
  void softDeleteOrRestore(DeleteRestoreOrderRequest request);
  GetOrderResponse get(GetOrderRequest request);
  CreateOrderFromCartResponse createFromCart(CreateOrderFromCartRequest request);
}
