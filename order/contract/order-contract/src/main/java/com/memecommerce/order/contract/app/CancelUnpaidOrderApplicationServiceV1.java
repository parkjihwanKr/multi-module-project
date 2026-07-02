package com.memecommerce.order.contract.app;

import com.memecommerce.order.contract.usecase.request.CancelOrderRequest;
import com.memecommerce.order.contract.usecase.response.CancelOrderResponse;

public interface CancelUnpaidOrderApplicationServiceV1 {
  CancelOrderResponse cancel(CancelOrderRequest request);
}
