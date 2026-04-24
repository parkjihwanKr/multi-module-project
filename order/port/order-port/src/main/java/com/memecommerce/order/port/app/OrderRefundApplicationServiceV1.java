package com.memecommerce.order.port.app;

import com.memecommerce.order.port.usecase.general.request.RefundOrderRequest;
import com.memecommerce.order.port.usecase.general.response.RefundOrderResponse;

public interface OrderRefundApplicationServiceV1 {
  RefundOrderResponse refundSync(RefundOrderRequest request);
}
