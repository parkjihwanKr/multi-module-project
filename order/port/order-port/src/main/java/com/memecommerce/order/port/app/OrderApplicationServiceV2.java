package com.memecommerce.order.port.app;

import com.memecommerce.common.pagination.PageResult;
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

public interface OrderApplicationServiceV2 {
  PrepareOrderResponse prepare(PrepareOrderRequest request);
  CancelOrderResponse cancel(CancelOrderRequest request);
  PageResult<GetMyOrderResult> getMySummarizedPage(GetMyOrderPageRequest request);
  PageResult<GetMyProductOrderResult> getMyProductSummarizedPage(
      GetMyProductOrderPageRequest request);
  PatchOrderResponse patch(PatchOrderRequest request);
  RefundOrderResponse refundSync(RefundOrderRequest request);
  void softDeleteOrRestore(DeleteRestoreOrderRequest request);
  GetOrderResponse get(GetOrderRequest request);
  ConfirmOrderPaymentResponse confirmPayment(ConfirmOrderPaymentRequest request);
}
