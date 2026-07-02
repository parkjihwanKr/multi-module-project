package com.memecommerce.order.contract.app;

import com.memecommerce.order.contract.usecase.request.RefundOrderRequest;
import com.memecommerce.order.contract.usecase.response.RefundOrderResponse;

public interface RefundOrderApplicationServiceV1 {
  RefundOrderResponse refund(RefundOrderRequest request);
}
