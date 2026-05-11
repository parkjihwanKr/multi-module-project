package com.memecommerce.order.app;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.order.port.app.OrderApplicationServiceV2;
import com.memecommerce.order.port.app.OrderCancelApplicationServiceV1;
import com.memecommerce.order.port.app.OrderConfirmPaymentApplicationServiceV1;
import com.memecommerce.order.port.app.OrderDeleteRestoreApplicationServiceV1;
import com.memecommerce.order.port.app.OrderPrepareApplicationServiceV1;
import com.memecommerce.order.port.app.OrderQueryApplicationServiceV1;
import com.memecommerce.order.port.app.OrderRefundApplicationServiceV1;
import com.memecommerce.order.port.app.OrderPatchApplicationServiceV1;
import com.memecommerce.order.port.usecase.general.request.CancelOrderRequest;
import com.memecommerce.order.port.usecase.general.request.GetMyOrderPageRequest;
import com.memecommerce.order.port.usecase.general.request.GetMyProductOrderPageRequest;
import com.memecommerce.order.port.usecase.general.request.PrepareOrderRequest;
import com.memecommerce.order.port.usecase.general.request.RefundOrderRequest;
import com.memecommerce.order.port.usecase.general.request.PatchOrderRequest;
import com.memecommerce.order.port.usecase.general.response.CancelOrderResponse;
import com.memecommerce.order.port.usecase.general.response.PrepareOrderResponse;
import com.memecommerce.order.port.usecase.general.response.RefundOrderResponse;
import com.memecommerce.order.port.usecase.general.response.PatchOrderResponse;
import com.memecommerce.order.port.usecase.general.result.GetMyOrderResult;
import com.memecommerce.order.port.usecase.general.result.GetMyProductOrderResult;
import com.memecommerce.order.port.usecase.request.ConfirmOrderPaymentRequest;
import com.memecommerce.order.port.usecase.request.DeleteRestoreOrderRequest;
import com.memecommerce.order.port.usecase.request.GetOrderRequest;
import com.memecommerce.order.port.usecase.response.ConfirmOrderPaymentResponse;
import com.memecommerce.order.port.usecase.response.GetOrderResponse;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class OrderApplicationServiceImplV2 implements OrderApplicationServiceV2 {

  private final OrderPrepareApplicationServiceV1 prepareApplicationService;
  private final OrderCancelApplicationServiceV1 cancelApplicationService;
  private final OrderQueryApplicationServiceV1 queryApplicationService;
  private final OrderPatchApplicationServiceV1 patchApplicationService;
  private final OrderRefundApplicationServiceV1 refundApplicationService;
  private final OrderDeleteRestoreApplicationServiceV1 deleteRestoreApplicationService;
  private final OrderConfirmPaymentApplicationServiceV1 orderConfirmPaymentApplicationService;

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
  public PageResult<GetMyOrderResult> getMySummarizedPage(GetMyOrderPageRequest request) {
    return queryApplicationService.getMySummarizedPage(request);
  }

  @Override
  public PageResult<GetMyProductOrderResult> getMyProductSummarizedPage(
      GetMyProductOrderPageRequest request) {
    return queryApplicationService.getMyProductSummarizedPage(request);
  }

  @Override
  public PatchOrderResponse patch(PatchOrderRequest request) {
    return patchApplicationService.patch(request);
  }

  @Override
  public RefundOrderResponse refundSync(RefundOrderRequest request) {
    return refundApplicationService.refundSync(request);
  }

  @Override
  public void softDeleteOrRestore(DeleteRestoreOrderRequest request) {
    deleteRestoreApplicationService.softDeleteOrRestore(request);
  }

  // 구매를 확정
  @Override
  public ConfirmOrderPaymentResponse confirmPayment(ConfirmOrderPaymentRequest request) {
    return orderConfirmPaymentApplicationService.confirmPayment(request);
  }
}
