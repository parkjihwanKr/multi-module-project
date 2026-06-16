package com.memecommerce.cart.port.repository;

import com.memecommerce.cart.domain.entity.Cart;
import java.time.Instant;
import java.util.List;

public interface CartTxnRepositoryV1 {
  void create(Cart cart);
  void hardDeleteByIdList(List<String> idList, String sub, Instant now);
}
