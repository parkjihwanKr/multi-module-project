package com.memecommerce.cart.port.app;

import com.memecommerce.cart.port.usecase.request.CreateCartItemRequest;
import com.memecommerce.cart.port.usecase.response.CreateCartItemResponse;

public interface CartApplicationServiceV1 {
  CreateCartItemResponse createItem(CreateCartItemRequest request);
}
