package com.memecommerce.order.port.app;

import com.memecommerce.order.port.usecase.request.CancelOrderRequest;
import com.memecommerce.order.port.usecase.response.CancelOrderResponse;

public interface CancelOrderApplicationServiceV1 {
  CancelOrderResponse cancel(CancelOrderRequest request);
}
