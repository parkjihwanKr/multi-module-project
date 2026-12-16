package com.memecommerce.cart.port.service;

import com.memecommerce.cart.domain.entity.Cart;
import com.memecommerce.cart.port.usecase.command.CreateCartCommand;
import java.util.List;

public interface CartCommandServiceV1 {
  Cart create(CreateCartCommand command);
  void hardDeleteByIdList(List<Cart> carts, String sub);
}
