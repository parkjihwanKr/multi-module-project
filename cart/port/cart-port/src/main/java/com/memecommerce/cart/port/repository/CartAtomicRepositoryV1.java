package com.memecommerce.cart.port.repository;

import com.memecommerce.cart.domain.entity.Cart;
import com.memecommerce.cart.port.usecase.command.PatchCartItemQuantityCommand;
import java.time.Instant;
import java.util.List;

public interface CartAtomicRepositoryV1 {
  void create(Cart cart);
  Cart patchItemQuantity(PatchCartItemQuantityCommand command, Instant now);
  void hardDeleteByIdList(List<String> idList);
}
