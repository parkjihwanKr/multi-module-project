package com.memecommerce.cart.port.service;

import com.memecommerce.cart.domain.entity.Cart;
import com.memecommerce.cart.port.usecase.command.CreateCartCommand;
import com.memecommerce.cart.port.usecase.command.PatchCartItemQuantityCommand;
import java.util.List;

public interface CartCommandServiceV1 {
  Cart create(CreateCartCommand command);
  Cart patchItemQuantity(PatchCartItemQuantityCommand command);
  void hardDeleteByIdList(List<String> idList, String sub);
}
