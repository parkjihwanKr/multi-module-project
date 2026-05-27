package com.memecommerce.cart.port.repository;

import com.memecommerce.cart.domain.entity.Cart;

public interface CartAtomicRepositoryV1 {
  void create(Cart cart);
}
