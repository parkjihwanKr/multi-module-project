package com.memecommerce.order.contract.app;

import com.memecommerce.order.contract.usecase.request.PrepareOrderRequest;
import com.memecommerce.order.contract.usecase.response.PrepareOrderResponse;

public interface PrepareOrderApplicationServiceV1 {
  PrepareOrderResponse prepare(PrepareOrderRequest request);
}
