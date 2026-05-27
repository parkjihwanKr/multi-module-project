package com.memecommerce.cart.port.service;

import com.memecommerce.cart.domain.entity.Cart;
import com.memecommerce.cart.port.usecase.command.CreateCartCommand;

public interface CartCommandServiceV1 {
  Cart create(CreateCartCommand command);
}
