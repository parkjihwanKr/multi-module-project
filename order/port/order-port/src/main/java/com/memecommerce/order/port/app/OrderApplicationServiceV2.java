package com.memecommerce.order.port.app;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.order.port.usecase.request.CancelOrderRequest;
import com.memecommerce.order.port.usecase.request.GetMyOrderPageRequest;
import com.memecommerce.order.port.usecase.request.GetMyItemOrderPageRequest;
import com.memecommerce.order.port.usecase.request.PrepareOrderRequest;
import com.memecommerce.order.port.usecase.request.RefundOrderRequest;
import com.memecommerce.order.port.usecase.request.PatchOrderRequest;
import com.memecommerce.order.port.usecase.response.CancelOrderResponse;
import com.memecommerce.order.port.usecase.response.PrepareOrderResponse;
import com.memecommerce.order.port.usecase.response.RefundOrderResponse;
import com.memecommerce.order.port.usecase.response.PatchOrderResponse;
import com.memecommerce.order.port.usecase.response.GetMyOrderResponse;
import com.memecommerce.order.port.usecase.response.GetMyItemOrderResponse;
import com.memecommerce.order.port.usecase.request.ConfirmOrderPaymentRequest;
import com.memecommerce.order.port.usecase.request.DeleteRestoreOrderRequest;
import com.memecommerce.order.port.usecase.request.GetOrderRequest;
import com.memecommerce.order.port.usecase.response.ConfirmOrderPaymentResponse;
import com.memecommerce.order.port.usecase.response.GetOrderResponse;

public interface OrderApplicationServiceV2 {
  PrepareOrderResponse prepare(PrepareOrderRequest request);
  CancelOrderResponse cancel(CancelOrderRequest request);
  PageResult<GetMyOrderResponse> getMySummaryPage(GetMyOrderPageRequest request);
  PageResult<GetMyItemOrderResponse> getMyItemSummaryPage(
      GetMyItemOrderPageRequest request);
  PatchOrderResponse patch(PatchOrderRequest request);
  RefundOrderResponse refundSync(RefundOrderRequest request);
  void softDeleteOrRestore(DeleteRestoreOrderRequest request);
  GetOrderResponse get(GetOrderRequest request);
  ConfirmOrderPaymentResponse confirmPayment(ConfirmOrderPaymentRequest request);
}
