package com.memecommerce.cart.infra.export;

import com.memecommerce.cart.domain.entity.Cart;
import com.memecommerce.cart.port.export.CartQueryOutboundPortV1;
import com.memecommerce.cart.port.repository.CartQueryRepositoryV1;
import com.memecommerce.cart.port.usecase.query.GetCartQuery;
import com.memecommerce.cart.port.usecase.snapshot.CartSnapshot;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class CartQueryOutboundPortImplV1 implements CartQueryOutboundPortV1{

  private final CartQueryRepositoryV1 cartQueryRepository;

  @Override
  public List<CartSnapshot> getSnapshot(GetCartQuery query) {
    List<Cart> carts = cartQueryRepository.findAll(query);
    return CartSnapshot.listOf(carts);
  }

  @Override
  public int getMyCartTotalCount(String sub) {
    return cartQueryRepository.getMyCartTotalCount(sub);
  }
}
