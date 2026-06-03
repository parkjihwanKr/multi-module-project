package com.memecommerce.order.port.app;

import com.memecommerce.order.port.usecase.checkout.request.CreateOrderFromCartRequest;
import com.memecommerce.order.port.usecase.checkout.response.CreateOrderFromCartResponse;

public interface CheckoutOrderApplicationServiceV1 {
  CreateOrderFromCartResponse createFromCart(CreateOrderFromCartRequest request);
}
