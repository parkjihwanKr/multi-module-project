package com.memecommerce.order.port.app;

import com.memecommerce.order.port.usecase.request.PatchOrderRequest;
import com.memecommerce.order.port.usecase.response.PatchOrderResponse;

public interface PatchOrderApplicationServiceV1 {
  PatchOrderResponse patch(PatchOrderRequest request);
}
