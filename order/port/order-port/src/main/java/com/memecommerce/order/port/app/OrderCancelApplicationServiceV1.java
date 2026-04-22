package com.memecommerce.order.port.app;

import com.memecommerce.order.port.usecase.general.request.CancelOrderRequest;
import com.memecommerce.order.port.usecase.general.response.CancelOrderResponse;

public interface OrderCancelApplicationServiceV1 {
  CancelOrderResponse cancel(CancelOrderRequest request);
}
