package com.memecommerce.order.app;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.order.port.app.OrderApplicationServiceV2;
import com.memecommerce.order.port.app.CancelOrderApplicationServiceV1;
import com.memecommerce.order.port.app.ConfirmOrderPaymentApplicationServiceV1;
import com.memecommerce.order.port.app.DeleteOrderApplicationServiceV1;
import com.memecommerce.order.port.app.PrepareOrderApplicationServiceV1;
import com.memecommerce.order.port.app.GetOrderApplicationServiceV1;
import com.memecommerce.order.port.app.RefundOrderApplicationServiceV1;
import com.memecommerce.order.port.app.PatchOrderApplicationServiceV1;
import com.memecommerce.order.port.usecase.request.CancelOrderRequest;
import com.memecommerce.order.port.usecase.request.GetMyOrderPageRequest;
import com.memecommerce.order.port.usecase.request.GetMyProductOrderPageRequest;
import com.memecommerce.order.port.usecase.request.PrepareOrderRequest;
import com.memecommerce.order.port.usecase.request.RefundOrderRequest;
import com.memecommerce.order.port.usecase.request.PatchOrderRequest;
import com.memecommerce.order.port.usecase.response.CancelOrderResponse;
import com.memecommerce.order.port.usecase.response.PrepareOrderResponse;
import com.memecommerce.order.port.usecase.response.RefundOrderResponse;
import com.memecommerce.order.port.usecase.response.PatchOrderResponse;
import com.memecommerce.order.port.usecase.result.GetMyOrderResult;
import com.memecommerce.order.port.usecase.result.GetMyProductOrderResult;
import com.memecommerce.order.port.usecase.request.ConfirmOrderPaymentRequest;
import com.memecommerce.order.port.usecase.request.DeleteRestoreOrderRequest;
import com.memecommerce.order.port.usecase.request.GetOrderRequest;
import com.memecommerce.order.port.usecase.response.ConfirmOrderPaymentResponse;
import com.memecommerce.order.port.usecase.response.GetOrderResponse;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class OrderApplicationServiceImplV2 implements OrderApplicationServiceV2 {

  private final PrepareOrderApplicationServiceV1 prepareApplicationService;
  private final CancelOrderApplicationServiceV1 cancelApplicationService;
  private final GetOrderApplicationServiceV1 queryApplicationService;
  private final PatchOrderApplicationServiceV1 patchApplicationService;
  private final RefundOrderApplicationServiceV1 refundApplicationService;
  private final DeleteOrderApplicationServiceV1 deleteRestoreApplicationService;
  private final ConfirmOrderPaymentApplicationServiceV1 orderConfirmPaymentApplicationService;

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
