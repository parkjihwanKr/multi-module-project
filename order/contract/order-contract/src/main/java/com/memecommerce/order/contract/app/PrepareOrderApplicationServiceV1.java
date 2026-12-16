package com.memecommerce.order.contract.app;

import com.memecommerce.order.contract.usecase.request.PrepareOrderLineRequest;
import com.memecommerce.order.contract.usecase.request.PrepareOrderRequest;
import com.memecommerce.order.contract.usecase.response.PrepareOrderLineResponse;
import com.memecommerce.order.contract.usecase.response.PrepareOrderResponse;

public interface PrepareOrderApplicationServiceV1 {
  // Legacy code
  PrepareOrderResponse prepare(PrepareOrderRequest request);
  PrepareOrderLineResponse prepareLine(PrepareOrderLineRequest request);
}
