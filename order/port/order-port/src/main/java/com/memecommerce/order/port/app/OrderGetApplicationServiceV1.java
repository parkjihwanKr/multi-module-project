package com.memecommerce.order.port.app;

import com.memecommerce.order.port.usecase.request.GetOrderRequest;
import com.memecommerce.order.port.usecase.response.GetOrderResponse;

public interface OrderGetApplicationServiceV1 {
  GetOrderResponse get(GetOrderRequest request);
}
