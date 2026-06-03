package com.memecommerce.order.port.app;

import com.memecommerce.order.port.usecase.request.RefundOrderRequest;
import com.memecommerce.order.port.usecase.response.RefundOrderResponse;

public interface RefundOrderApplicationServiceV1 {
  RefundOrderResponse refundSync(RefundOrderRequest request);
}
