package com.memecommerce.order.port.app;

import com.memecommerce.order.port.usecase.general.request.PrepareOrderRequest;
import com.memecommerce.order.port.usecase.general.response.PrepareOrderResponse;

public interface OrderPrepareApplicationServiceV1 {
  PrepareOrderResponse prepare(PrepareOrderRequest request);
}
