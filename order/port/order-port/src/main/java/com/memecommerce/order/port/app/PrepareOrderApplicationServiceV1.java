package com.memecommerce.order.port.app;

import com.memecommerce.order.port.usecase.request.PrepareOrderRequest;
import com.memecommerce.order.port.usecase.response.PrepareOrderResponse;

public interface PrepareOrderApplicationServiceV1 {
  PrepareOrderResponse prepare(PrepareOrderRequest request);
}
