package com.memecommerce.order.port.app;

import com.memecommerce.order.port.usecase.general.request.PatchOrderRequest;
import com.memecommerce.order.port.usecase.general.response.PatchOrderResponse;

public interface OrderPatchApplicationServiceV1 {
  PatchOrderResponse patch(PatchOrderRequest request);
}
