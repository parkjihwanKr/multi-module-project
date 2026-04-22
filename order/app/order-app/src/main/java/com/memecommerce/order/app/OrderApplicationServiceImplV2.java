package com.memecommerce.order.app;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.order.port.app.OrderApplicationServiceV2;
import com.memecommerce.order.port.app.OrderCancelApplicationServiceV1;
import com.memecommerce.order.port.app.OrderCheckoutApplicationServiceV1;
import com.memecommerce.order.port.app.OrderDeleteRestoreApplicationServiceV1;
import com.memecommerce.order.port.app.OrderGetApplicationServiceV1;
import com.memecommerce.order.port.app.OrderMyProductOrderPageApplicationServiceV1;
import com.memecommerce.order.port.app.OrderRefundApplicationServiceV1;
import com.memecommerce.order.port.app.OrderUpdateApplicationServiceV1;
import com.memecommerce.order.port.usecase.general.request.CancelOrderRequest;
import com.memecommerce.order.port.usecase.general.request.CheckoutOrderRequest;
import com.memecommerce.order.port.usecase.general.request.GetMyProductOrderPageRequest;
import com.memecommerce.order.port.usecase.general.request.RefundOrderRequest;
import com.memecommerce.order.port.usecase.general.request.UpdateOrderRequest;
import com.memecommerce.order.port.usecase.general.response.CancelOrderResponse;
import com.memecommerce.order.port.usecase.general.response.CheckoutOrderResponse;
import com.memecommerce.order.port.usecase.general.response.RefundOrderResponse;
import com.memecommerce.order.port.usecase.general.response.UpdateOrderResponse;
import com.memecommerce.order.port.usecase.general.result.GetMyProductOrderResult;
import com.memecommerce.order.port.usecase.request.DeleteRestoreOrderRequest;
import com.memecommerce.order.port.usecase.request.GetOrderRequest;
import com.memecommerce.order.port.usecase.response.GetOrderResponse;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class OrderApplicationServiceImplV2 implements OrderApplicationServiceV2 {

  private final OrderCheckoutApplicationServiceV1 checkoutApplicationService;
  private final OrderCancelApplicationServiceV1 cancelApplicationService;
  private final OrderMyProductOrderPageApplicationServiceV1 myProductOrderPageApplicationService;
  private final OrderUpdateApplicationServiceV1 updateApplicationService;
  private final OrderRefundApplicationServiceV1 refundApplicationService;
  private final OrderDeleteRestoreApplicationServiceV1 deleteRestoreApplicationService;
  private final OrderGetApplicationServiceV1 getApplicationService;

  @Override
  public CheckoutOrderResponse checkout(CheckoutOrderRequest request) {
    return checkoutApplicationService.checkout(request);
  }

  @Override
  public CancelOrderResponse cancel(CancelOrderRequest request) {
    return cancelApplicationService.cancel(request);
  }

  @Override
  public PageResult<GetMyProductOrderResult> getMyProductSummarizedPage(
      GetMyProductOrderPageRequest request) {
    return myProductOrderPageApplicationService.getMyProductSummarizedPage(request);
  }

  @Override
  public UpdateOrderResponse update(UpdateOrderRequest request) {
    return updateApplicationService.update(request);
  }

  @Override
  public RefundOrderResponse refundSync(RefundOrderRequest request) {
    return refundApplicationService.refundSync(request);
  }

  @Override
  public void softDeleteOrRestore(DeleteRestoreOrderRequest request) {
    deleteRestoreApplicationService.softDeleteOrRestore(request);
  }

  @Override
  public GetOrderResponse get(GetOrderRequest request) {
    return getApplicationService.get(request);
  }
}
