package com.memecommerce.order.port.app;

import com.memecommerce.order.port.usecase.request.CancelOrderRequest;
import com.memecommerce.order.port.usecase.response.CancelOrderResponse;

public interface CancelUnpaidOrderApplicationServiceV1 {
  CancelOrderResponse cancel(CancelOrderRequest request);
}
