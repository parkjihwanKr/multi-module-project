package com.memecommerce.order.contract.app;

import com.memecommerce.order.contract.usecase.request.SellerCancelProductOrderRequest;
import com.memecommerce.order.contract.usecase.response.CancelOrderResponse;

public interface SellerCancelProductOrderApplicationServiceV1 {
  CancelOrderResponse cancel(SellerCancelProductOrderRequest request);
}
