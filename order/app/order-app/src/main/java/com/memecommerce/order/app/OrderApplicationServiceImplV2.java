package com.memecommerce.order.app;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.order.contract.app.CancelUnpaidOrderApplicationServiceV1;
import com.memecommerce.order.contract.app.CheckoutOrderApplicationServiceV1;
import com.memecommerce.order.contract.app.DeleteOrderApplicationServiceV1;
import com.memecommerce.order.contract.app.GetOrderApplicationServiceV1;
import com.memecommerce.order.contract.app.OrderApplicationServiceV2;
import com.memecommerce.order.contract.app.PrepareOrderApplicationServiceV1;
import com.memecommerce.order.contract.app.RefundOrderApplicationServiceV1;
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
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class OrderApplicationServiceImplV2 implements OrderApplicationServiceV2 {

  private final PrepareOrderApplicationServiceV1 prepareApplicationService;
  private final CancelUnpaidOrderApplicationServiceV1 cancelApplicationService;
  private final GetOrderApplicationServiceV1 queryApplicationService;
  private final RefundOrderApplicationServiceV1 refundApplicationService;
  private final DeleteOrderApplicationServiceV1 deleteRestoreApplicationService;
  private final CheckoutOrderApplicationServiceV1 checkoutOrderApplicationService;

  @Override
  public PrepareOrderResponse prepare(PrepareOrderRequest request) {
    return prepareApplicationService.prepare(request);
  }

  @Override
  public CancelOrderResponse cancel(CancelOrderRequest request) {
    return cancelApplicationService.cancel(request);
  }

  @Override
  public GetOrderResponse get(GetOrderRequest request) {
    return queryApplicationService.get(request);
  }

  @Override
  public PageResult<GetMyOrderResponse> getMySummaryPage(GetMyOrderPageRequest request) {
    return queryApplicationService.getMySummaryPage(request);
  }

  @Override
  public PageResult<GetMyItemOrderResponse> getMyItemSummaryPage(
      GetMyItemOrderPageRequest request) {
    return queryApplicationService.getMyItemSummaryPage(request);
  }

  @Override
  public RefundOrderResponse refund(RefundOrderRequest request) {
    return refundApplicationService.refund(request);
  }

  @Override
  public void softDeleteOrRestore(DeleteRestoreOrderRequest request) {
    deleteRestoreApplicationService.softDeleteOrRestore(request);
  }

  @Override
  public CreateOrderFromCartResponse createFromCart(CreateOrderFromCartRequest request) {
    return checkoutOrderApplicationService.createFromCart(request);
  }
}
