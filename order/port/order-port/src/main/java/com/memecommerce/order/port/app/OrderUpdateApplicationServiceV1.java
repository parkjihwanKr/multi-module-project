package com.memecommerce.order.port.app;

import com.memecommerce.order.port.usecase.general.request.UpdateOrderRequest;
import com.memecommerce.order.port.usecase.general.response.UpdateOrderResponse;

public interface OrderUpdateApplicationServiceV1 {
  UpdateOrderResponse update(UpdateOrderRequest request);
}
