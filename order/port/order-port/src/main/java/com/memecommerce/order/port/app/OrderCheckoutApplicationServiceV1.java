package com.memecommerce.order.port.app;

import com.memecommerce.order.port.usecase.general.request.CheckoutOrderRequest;
import com.memecommerce.order.port.usecase.general.response.CheckoutOrderResponse;

public interface OrderCheckoutApplicationServiceV1 {
  CheckoutOrderResponse checkout(CheckoutOrderRequest request);
}
