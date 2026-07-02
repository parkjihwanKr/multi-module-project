package com.memecommerce.order.contract.app;

import com.memecommerce.order.contract.usecase.request.CreateOrderFromCartRequest;
import com.memecommerce.order.contract.usecase.response.CreateOrderFromCartResponse;

public interface CheckoutOrderApplicationServiceV1 {
  CreateOrderFromCartResponse createFromCart(CreateOrderFromCartRequest request);
}
